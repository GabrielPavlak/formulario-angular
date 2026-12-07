package br.edu.setrem.banco;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import io.agroal.api.AgroalDataSource;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Regras de negocio: valores em centavos, validacao no servidor,
 * transacoes atomicas e bloqueio de contas para evitar corrida.
 */
@ApplicationScoped
public class BankService {
  @Inject AgroalDataSource dataSource;

  private Connection connect() throws SQLException{return dataSource.getConnection();}
  private ApiException dbError(SQLException error){
    return new ApiException(500,"Falha no banco de dados do simulador.");
  }
  private String label(String raw,String field,int min,int max){
    if(raw==null||raw.trim().length()<min||raw.trim().length()>max)
      throw ApiException.bad(field+" deve ter de "+min+" a "+max+" caracteres.");
    return raw.trim();
  }
  private long positive(Long value,String field){
    if(value==null||value<=0)throw ApiException.bad(field+" inválido.");
    return value;
  }
  private long money(Long value){
    if(value==null||value<1||value>999_999_999L)
      throw ApiException.bad("Valor fictício deve ser positivo e informado em centavos.");
    return value;
  }
  private LocalDate date(String iso){
    try{
      LocalDate value=LocalDate.parse(iso);
      if(value.isAfter(LocalDate.now()))throw ApiException.bad("Não é permitido lançar data futura.");
      return value;
    }catch(DateTimeParseException|NullPointerException e){
      throw ApiException.bad("Data inválida; use AAAA-MM-DD.");
    }
  }
  private void lockedAccount(Connection c,long id)throws SQLException{
    try(PreparedStatement q=c.prepareStatement("SELECT id FROM accounts WHERE id=? AND active=TRUE FOR UPDATE")){
      q.setLong(1,id);
      try(ResultSet rs=q.executeQuery()){
        if(!rs.next())throw ApiException.missing("Conta fictícia não encontrada.");
      }
    }
  }
  private long balance(Connection c,long accountId)throws SQLException{
    try(PreparedStatement q=c.prepareStatement("""
      SELECT COALESCE(SUM(CASE WHEN type IN ('ENTRADA','TRANSFERENCIA_ENTRADA')
        THEN amount_cents ELSE -amount_cents END),0)
      FROM movements WHERE account_id=?""")){
      q.setLong(1,accountId);
      try(ResultSet rs=q.executeQuery()){rs.next();return rs.getLong(1);}
    }
  }
  private void validateHistory(Connection c,long accountId)throws SQLException{
    long saldo=0;
    try(PreparedStatement q=c.prepareStatement(
      "SELECT type,amount_cents FROM movements WHERE account_id=? ORDER BY occurred_on,id")){
      q.setLong(1,accountId);
      try(ResultSet rs=q.executeQuery()){
        while(rs.next()){
          boolean income=rs.getString(1).equals("ENTRADA")||rs.getString(1).equals("TRANSFERENCIA_ENTRADA");
          saldo+=income?rs.getLong(2):-rs.getLong(2);
          if(saldo<0)throw ApiException.unprocessable(
            "Saldo insuficiente na data informada; nenhuma movimentação foi registrada.");
        }
      }
    }
  }
  private long insertMovement(Connection c,long accountId,Long categoryId,String transferId,
      String type,long cents,LocalDate date,String description)throws SQLException{
    try(PreparedStatement q=c.prepareStatement("""
      INSERT INTO movements(account_id,category_id,transfer_id,type,amount_cents,occurred_on,description)
      VALUES (?,?,?,?,?,?,?)""",Statement.RETURN_GENERATED_KEYS)){
      q.setLong(1,accountId);
      if(categoryId==null)q.setNull(2,Types.BIGINT);else q.setLong(2,categoryId);
      if(transferId==null)q.setNull(3,Types.VARCHAR);else q.setString(3,transferId);
      q.setString(4,type);q.setLong(5,cents);q.setDate(6,java.sql.Date.valueOf(date));q.setString(7,description);
      q.executeUpdate();
      try(ResultSet keys=q.getGeneratedKeys()){
        if(!keys.next())throw new SQLException("Chave não gerada");
        return keys.getLong(1);
      }
    }
  }

  public List<Map<String,Object>> accounts(){
    List<Map<String,Object>> result=new ArrayList<>();
    try(Connection c=connect();
       PreparedStatement q=c.prepareStatement("""
         SELECT a.id,a.name,a.code,
         COALESCE(SUM(CASE WHEN m.type IN ('ENTRADA','TRANSFERENCIA_ENTRADA')
             THEN m.amount_cents ELSE -m.amount_cents END),0) AS balance_cents,
         COUNT(m.id) AS entries_count
         FROM accounts a LEFT JOIN movements m ON m.account_id=a.id
         WHERE a.active=TRUE GROUP BY a.id,a.name,a.code ORDER BY a.id""");
       ResultSet rs=q.executeQuery()){
      while(rs.next())result.add(Map.of("id",rs.getLong("id"),
        "name",rs.getString("name"),"code",rs.getString("code"),
        "balanceCents",rs.getLong("balance_cents"),"entriesCount",rs.getLong("entries_count")));
      return result;
    }catch(SQLException e){throw dbError(e);}
  }
  public List<Map<String,Object>> categories(){
    List<Map<String,Object>> result=new ArrayList<>();
    try(Connection c=connect();
        PreparedStatement q=c.prepareStatement(
          "SELECT id,name,type FROM categories ORDER BY type,name");
        ResultSet rs=q.executeQuery()){
      while(rs.next())result.add(Map.of("id",rs.getLong(1),"name",rs.getString(2),"type",rs.getString(3)));
      return result;
    }catch(SQLException e){throw dbError(e);}
  }

  @Transactional
  public Map<String,Object> createAccount(Inputs.Account input){
    String name=label(input==null?null:input.name(),"Nome da conta",3,100);
    try(Connection c=connect()){
      long id=Database.addAccount(c,name);
      return Map.of("id",id,"name",name,"code","SIM-"+String.format("%05d",id),"balanceCents",0);
    }catch(SQLException e){throw dbError(e);}
  }

  @Transactional
  public Map<String,Object> createCategory(Inputs.Category input){
    String name=label(input==null?null:input.name(),"Nome da categoria",3,60);
    String type=input.type();
    if(!"ENTRADA".equals(type)&&!"SAIDA".equals(type))
      throw ApiException.bad("Tipo de categoria deve ser ENTRADA ou SAIDA.");
    try(Connection c=connect()){
      try(PreparedStatement check=c.prepareStatement("SELECT id FROM categories WHERE LOWER(name)=LOWER(?) AND type=?")){
        check.setString(1,name);check.setString(2,type);
        try(ResultSet rs=check.executeQuery()){
          if(rs.next())throw ApiException.conflict("Esta categoria já existe neste tipo.");
        }
      }
      try(PreparedStatement q=c.prepareStatement("INSERT INTO categories(name,type) VALUES (?,?)",Statement.RETURN_GENERATED_KEYS)){
        q.setString(1,name);q.setString(2,type);q.executeUpdate();
        try(ResultSet keys=q.getGeneratedKeys()){
          keys.next();return Map.of("id",keys.getLong(1),"name",name,"type",type);
        }
      }
    }catch(SQLException e){throw dbError(e);}
  }

  @Transactional
  public Map<String,Object> createMovement(Inputs.Movement input){
    if(input==null)throw ApiException.bad("Informe a movimentação.");
    long accountId=positive(input.accountId(),"Conta");
    long categoryId=positive(input.categoryId(),"Categoria");
    long cents=money(input.amountCents());
    String type=input.type();
    if(!"ENTRADA".equals(type)&&!"SAIDA".equals(type))
      throw ApiException.bad("Tipo deve ser ENTRADA ou SAIDA.");
    String desc=label(input.description(),"Descrição",3,180);
    LocalDate occurred=date(input.occurredOn());
    try(Connection c=connect()){
      lockedAccount(c,accountId);
      try(PreparedStatement q=c.prepareStatement("SELECT type FROM categories WHERE id=?")){
        q.setLong(1,categoryId);
        try(ResultSet rs=q.executeQuery()){
          if(!rs.next())throw ApiException.missing("Categoria não encontrada.");
          if(!type.equals(rs.getString(1)))
            throw ApiException.bad("Categoria incompatível com o tipo de lançamento.");
        }
      }
      long id=insertMovement(c,accountId,categoryId,null,type,cents,occurred,desc);
      validateHistory(c,accountId);
      return Map.of("id",id,"balanceCents",balance(c,accountId),"message","Lançamento fictício registrado.");
    }catch(SQLException e){throw dbError(e);}
  }

  @Transactional
  public Map<String,Object> transfer(Inputs.Transfer input){
    if(input==null)throw ApiException.bad("Informe a transferência.");
    long from=positive(input.fromAccountId(),"Conta de origem");
    long to=positive(input.toAccountId(),"Conta destinatária");
    if(from==to)throw ApiException.bad("Origem e destino devem ser diferentes.");
    long cents=money(input.amountCents());
    String desc=label(input.description(),"Descrição da transferência",3,180);
    String key=label(input.requestKey(),"Identificador de transferência",8,100);
    LocalDate occurred=date(input.occurredOn());

    try(Connection c=connect()){
      // Bloqueio sempre na mesma ordem para evitar deadlocks.
      lockedAccount(c,Math.min(from,to));
      lockedAccount(c,Math.max(from,to));
      try(PreparedStatement existing=c.prepareStatement("""
        SELECT id,from_account_id,to_account_id,amount_cents,occurred_on,description
        FROM transfers WHERE request_key=?""")){
        existing.setString(1,key);
        try(ResultSet rs=existing.executeQuery()){
          if(rs.next()){
            boolean same=rs.getLong("from_account_id")==from&&rs.getLong("to_account_id")==to
              &&rs.getLong("amount_cents")==cents
              &&occurred.equals(rs.getDate("occurred_on").toLocalDate())
              &&desc.equals(rs.getString("description"));
            if(!same)throw ApiException.conflict("Identificador já usado para outra transferência.");
            return Map.of("id",rs.getString("id"),"duplicate",true,
              "fromBalanceCents",balance(c,from),"toBalanceCents",balance(c,to));
          }
        }
      }
      if(balance(c,from)<cents)throw ApiException.unprocessable("Saldo fictício insuficiente.");
      String transferId=UUID.randomUUID().toString();
      try(PreparedStatement q=c.prepareStatement("""
        INSERT INTO transfers(id,request_key,from_account_id,to_account_id,amount_cents,occurred_on,description)
        VALUES (?,?,?,?,?,?,?)""")){
        q.setString(1,transferId);q.setString(2,key);q.setLong(3,from);q.setLong(4,to);
        q.setLong(5,cents);q.setDate(6,java.sql.Date.valueOf(occurred));q.setString(7,desc);
        q.executeUpdate();
      }
      insertMovement(c,from,null,transferId,"TRANSFERENCIA_SAIDA",cents,occurred,desc);
      insertMovement(c,to,null,transferId,"TRANSFERENCIA_ENTRADA",cents,occurred,desc);
      validateHistory(c,from);validateHistory(c,to);
      return Map.of("id",transferId,"duplicate",false,"fromBalanceCents",balance(c,from),
        "toBalanceCents",balance(c,to),"message","Transferência fictícia entre contas concluída.");
    }catch(SQLException e){throw dbError(e);}
  }

  public List<Map<String,Object>> transactions(Long accountId,Long categoryId,
      String type,String from,String to,String q) {
    if(accountId!=null&&accountId<1||categoryId!=null&&categoryId<1)
      throw ApiException.bad("Filtro de conta ou categoria inválido.");
    if(type!=null&&!type.isBlank()
        &&!List.of("ENTRADA","SAIDA","TRANSFERENCIA_ENTRADA","TRANSFERENCIA_SAIDA").contains(type))
      throw ApiException.bad("Tipo de filtro inválido.");
    LocalDate start=(from==null||from.isBlank())?null:date(from);
    LocalDate end=(to==null||to.isBlank())?null:date(to);
    if(start!=null&&end!=null&&start.isAfter(end))throw ApiException.bad("Período de consulta inválido.");
    if(q!=null&&q.length()>100)throw ApiException.bad("Busca muito longa.");
    StringBuilder sql=new StringBuilder("""
      SELECT m.id,m.account_id,a.name AS account_name,a.code AS account_code,
      m.category_id,c.name AS category_name,m.type,m.amount_cents,m.occurred_on,m.description,m.transfer_id
      FROM movements m JOIN accounts a ON a.id=m.account_id
      LEFT JOIN categories c ON c.id=m.category_id WHERE 1=1
      """);
    List<Object> args=new ArrayList<>();
    if(accountId!=null){sql.append(" AND m.account_id=?");args.add(accountId);}
    if(categoryId!=null){sql.append(" AND m.category_id=?");args.add(categoryId);}
    if(type!=null&&!type.isBlank()){sql.append(" AND m.type=?");args.add(type);}
    if(start!=null){sql.append(" AND m.occurred_on>=?");args.add(java.sql.Date.valueOf(start));}
    if(end!=null){sql.append(" AND m.occurred_on<=?");args.add(java.sql.Date.valueOf(end));}
    if(q!=null&&!q.isBlank()){
      sql.append(" AND (LOWER(m.description) LIKE ? OR LOWER(a.name) LIKE ?)");
      String match="%"+q.trim().toLowerCase(Locale.ROOT)+"%";
      args.add(match);args.add(match);
    }
    sql.append(" ORDER BY m.occurred_on DESC,m.id DESC LIMIT 500");
    List<Map<String,Object>> result=new ArrayList<>();
    try(Connection c=connect();PreparedStatement ps=c.prepareStatement(sql.toString())){
      for(int i=0;i<args.size();i++)ps.setObject(i+1,args.get(i));
      try(ResultSet rs=ps.executeQuery()){
        while(rs.next()){
          Map<String,Object> row=new LinkedHashMap<>();
          row.put("id",rs.getLong("id"));
          row.put("accountId",rs.getLong("account_id"));
          row.put("accountName",rs.getString("account_name"));
          row.put("accountCode",rs.getString("account_code"));
          long cid=rs.getLong("category_id");
          row.put("categoryId",rs.wasNull()?null:cid);
          row.put("categoryName",rs.getString("category_name"));
          row.put("type",rs.getString("type"));
          row.put("amountCents",rs.getLong("amount_cents"));
          row.put("occurredOn",rs.getDate("occurred_on").toString());
          row.put("description",rs.getString("description"));
          row.put("transferId",rs.getString("transfer_id"));
          result.add(row);
        }
      }
      return result;
    }catch(SQLException e){throw dbError(e);}
  }

  public Map<String,Object> overview(){
    List<Map<String,Object>> entries=accounts();
    long total=entries.stream().mapToLong(a->((Number)a.get("balanceCents")).longValue()).sum();
    List<Map<String,Object>> recent=transactions(null,null,null,null,null,null);
    return Map.of("accounts",entries,"totalBalanceCents",total,
      "recentTransactions",recent.subList(0,Math.min(8,recent.size())),
      "mode","simulacao");
  }
}
