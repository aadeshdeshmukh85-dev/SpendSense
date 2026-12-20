package app;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@SpringBootApplication
@RestController
@RequestMapping("/api")
public class SpendSense {
    public static void main(String[] args) { SpringApplication.run(SpendSense.class,args); }
    private final JdbcTemplate db;
    private final Risk risk;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private static final long LIMIT = 10000000L;
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final List<String> CATEGORIES = List.of("Food","Shopping","Travel","Bills","Health","Other");

    public SpendSense(JdbcTemplate db,Risk risk){this.db=db; this.risk=risk;}

    record Login(String email,String password){}
    record Payment(String merchant,String category,BigDecimal amount,boolean abroad){}
    record Card(boolean frozen,BigDecimal budget){}
    record Entry(long id,String merchant,String category,long paise,boolean abroad,long created,
                 int score,String decision,String reason){}
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> error(ResponseStatusException e){
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",e.getReason()));
    }
    private static void check(boolean ok,String message){
        if(!ok) throw new ResponseStatusException(BAD_REQUEST,message);
    }
    static long money(BigDecimal value){
        check(value!=null && value.scale()<=2 && value.signum()>0 &&
              value.compareTo(BigDecimal.valueOf(100000))<=0,"Enter ₹0.01 to ₹1,00,000 with up to two decimals.");
        return value.movePointRight(2).longValueExact();
    }
    private String owner(HttpSession session){
        String email=(String)session.getAttribute("owner");
        if(email==null) throw new ResponseStatusException(UNAUTHORIZED,"Sign in to continue.");
        return email;
    }
    private void lock(String email){
        db.queryForObject("SELECT email FROM members WHERE email=? FOR UPDATE",String.class,email);
    }
    private void add(String email,String password){
        try { db.update("INSERT INTO members(email,pass_hash) VALUES(?,?)",email,encoder.encode(password)); }
        catch(DuplicateKeyException e){throw new ResponseStatusException(CONFLICT,"Email is already registered.");}
    }
    @Transactional
    @PostMapping(value="/auth/{action}",consumes="application/json")
    public Map<String,String> auth(@PathVariable("action") String action,@RequestBody Login data,HttpServletRequest req){
        String email;
        if(action.equals("demo")){
            email="demo-"+UUID.randomUUID()+"@example.test";
            add(email,UUID.randomUUID().toString());
            seed(email);
        } else {
            email=Objects.toString(data.email,"").trim().toLowerCase(Locale.ROOT);
            check(email.length()<=120 && email.matches("[^ @]+@[^ @]+[.][^ @]+"),"Enter a valid email.");
            check(data.password!=null && data.password.length()>=8 &&
                data.password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72,"Use 8 or more characters, up to 72 bytes.");
            if(action.equals("register")) add(email,data.password);
            else {
                check(action.equals("login"),"Unknown action.");
                var hashes=db.queryForList("SELECT pass_hash FROM members WHERE email=?",String.class,email);
                if(hashes.isEmpty() || !encoder.matches(data.password,hashes.get(0)))
                    throw new ResponseStatusException(UNAUTHORIZED,"Incorrect email or password.");
            }
        }
        req.getSession().invalidate();
        req.getSession(true).setAttribute("owner",email);
        return Map.of("email",email);
    }
    @PostMapping(value="/logout",consumes="application/json")
    public void logout(HttpSession session){session.invalidate();}

    private List<Entry> entries(String email,String key){
        return db.query("SELECT * FROM charges WHERE owner_email=? "+
            (key==null?"ORDER BY created_ms DESC,id DESC":"AND request_key=?"),
            (r,i)->new Entry(r.getLong("id"),r.getString("merchant"),r.getString("category"),
                r.getLong("paise"),r.getBoolean("abroad"),r.getLong("created_ms"),r.getInt("score"),
                r.getString("decision"),r.getString("reason")),
            key==null?new Object[]{email}:new Object[]{email,key});
    }
    @GetMapping("/dashboard")
    public Map<String,Object> dashboard(HttpSession session){
        String email=owner(session);
        return Map.of("email",email,"limit",LIMIT,"budget",db.queryForObject("SELECT budget FROM members WHERE email=?",Long.class,email),
            "frozen",frozen(email),"entries",entries(email,null),"month",YearMonth.now(INDIA).toString(),"categories",CATEGORIES);
    }
    private boolean frozen(String email){
        return db.queryForObject("SELECT frozen FROM members WHERE email=?",Boolean.class,email);
    }
    @PutMapping(value="/card",consumes="application/json")
    public void settings(HttpSession session,@RequestBody Card card){
        db.update("UPDATE members SET frozen=?,budget=? WHERE email=?",card.frozen,money(card.budget),owner(session));
    }
    private void insert(String email,String key,String name,String category,long amount,boolean foreign,long now,int score,String state,String reason){
        db.update("INSERT INTO charges(owner_email,request_key,merchant,category,paise,abroad,created_ms,score,decision,reason) VALUES(?,?,?,?,?,?,?,?,?,?)",
            email,key,name,category,amount,foreign,now,score,state,reason);
    }
    @Transactional
    @PostMapping(value="/payments",consumes="application/json")
    public Entry pay(HttpSession session,@RequestHeader("Idempotency-Key") String key,@RequestBody Payment p){
        String email=owner(session);
        check(key.matches("[A-Za-z0-9_-]{8,64}"),"Supply a unique request key.");
        String name=Objects.toString(p.merchant,"").strip();
        check(!name.isEmpty() && name.length()<=60 && p.category!=null && CATEGORIES.contains(p.category),"Check merchant and category.");
        long amount=money(p.amount);
        lock(email);
        var previous=entries(email,key);
        if(!previous.isEmpty()){
            var old=previous.get(0);
            if(!old.merchant.equals(name)||!old.category.equals(p.category)||old.paise!=amount||old.abroad!=p.abroad)
                throw new ResponseStatusException(CONFLICT,"Request key reused with different details.");
            return old;
        }
        long now=System.currentTimeMillis();
        long start=YearMonth.now(INDIA).atDay(1).atStartOfDay(INDIA).toInstant().toEpochMilli();
        long spent=db.queryForObject("SELECT COALESCE(SUM(paise),0) FROM charges WHERE owner_email=? AND decision='Approved' AND created_ms>=?",Long.class,email,start);
        int recent=db.queryForObject("SELECT COUNT(*) FROM charges WHERE owner_email=? AND created_ms>=?",Integer.class,email,now-600000);
        int score=risk.score(amount/100d,p.abroad,recent);
        String state="Approved",reason="Within card rules";
        if(frozen(email)){state="Blocked";reason="Card frozen";}
        else if(amount+spent>LIMIT){state="Blocked";reason="Monthly credit limit exceeded";}
        else if(score>=80){state="Blocked";reason="High model score";}
        else if(score>=40){state="Review";reason="Elevated model score";}
        if(amount>=3000000) reason+=" · large amount";
        if(p.abroad) reason+=" · international";
        if(recent>=3) reason+=" · frequent attempts";
        insert(email,key,name,p.category,amount,p.abroad,now,score,state,reason);
        return entries(email,key).get(0);
    }
    private void seed(String email){
        String[] names={"Blue Tokai","Amazon","Metro Pass","Jio Fiber","Apollo","Swiggy","BookMyShow","Uber","Myntra","Air India","Blinkit","Overseas Market"};
        int[] amounts={380,2749,1250,999,680,460,850,340,2290,5200,714,92000};
        int[] categories={0,1,2,3,4,0,5,2,1,2,0,1};
        long now=System.currentTimeMillis();
        for(int i=0;i<24;i++){
            int n=i%12;
            boolean abroad=n==11;
            long date=now-(i<12? (i+1)*5L*3600000 : (i+10)*86400000L);
            int amount=amounts[n]+(i>=12?75:0);
            insert(email,"seed_"+i,names[n],CATEGORIES.get(categories[n]),amount*100L,abroad,date,
                risk.local(amount,abroad,0),abroad?"Blocked":"Approved",abroad?"Sample · international alert":"Sample purchase");
        }
    }
}
