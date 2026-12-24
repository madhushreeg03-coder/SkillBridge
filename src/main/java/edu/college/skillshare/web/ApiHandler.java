package edu.college.skillshare.web;

import com.sun.net.httpserver.HttpExchange;
import edu.college.skillshare.Database;
import edu.college.skillshare.security.*;
import edu.college.skillshare.service.SkillService;
import edu.college.skillshare.service.LearningAssistant;
import java.io.IOException;
import java.sql.*;
import java.util.*;
import java.util.regex.*;

public class ApiHandler extends HttpHandlerBase {
    private final SkillService skills;
    public ApiHandler(SessionManager sessions,SkillService skills){super(sessions);this.skills=skills;}

    @Override public void handle(HttpExchange x) throws IOException {
        try {
            String path=x.getRequestURI().getPath();
            if(path.equals("/api/register")){register(x);return;}
            if(path.equals("/api/login")){login(x);return;}
            if(path.equals("/api/logout")){logout(x);return;}
            Integer uid=user(x);if(uid==null){error(x,401,"Please log in first.");return;}
            if(path.equals("/api/me")){me(x,uid);return;}
            if(path.equals("/api/ai/chat") && x.getRequestMethod().equals("POST")){ok(x,LearningAssistant.answer(str(body(x),"question")));return;}
            if(path.equals("/api/ai/roadmap") && x.getRequestMethod().equals("POST")){Map<String,Object>b=body(x);ok(x,LearningAssistant.roadmap(str(b,"skill"),str(b,"level"),str(b,"pace")));return;}
            if(path.equals("/api/skills")&&x.getRequestMethod().equals("GET")){ok(x,skills.browseSkills(uid));return;}
            if(path.equals("/api/skills")&&x.getRequestMethod().equals("POST")){Map<String,Object>b=body(x);String n=str(b,"name"),d=str(b,"description");if(n.length()<2||n.length()>60||d.length()<5||d.length()>500)throw new IllegalArgumentException("Skill name must be 2-60 characters and description 5-500 characters.");skills.addSkill(uid,n,d);ok(x,Map.of("message","Skill posted."));return;}
            if(path.equals("/api/requests")&&x.getRequestMethod().equals("POST")){skills.requestSkill(uid,number(body(x),"skillId"));ok(x,Map.of("message","Request sent privately."));return;}
            if(path.equals("/api/requests/incoming")){ok(x,skills.incoming(uid));return;}
            if(path.equals("/api/requests/mine")){ok(x,skills.mine(uid));return;}
            if(path.matches("/api/requests/\\d+/status")){Pattern p=Pattern.compile("/api/requests/(\\d+)/status");Matcher m=p.matcher(path);m.matches();Map<String,Object>b=body(x);skills.updateRequest(uid,Integer.parseInt(m.group(1)),str(b,"status"));ok(x,Map.of("message","Request updated."));return;}
            if(path.equals("/api/chats")){ok(x,skills.acceptedFor(uid));return;}
            if(path.matches("/api/chats/\\d+/messages")){int id=Integer.parseInt(path.split("/")[3]);if(x.getRequestMethod().equals("GET")){ok(x,skills.messages(uid,id));return;}if(x.getRequestMethod().equals("POST")){String message=str(body(x),"body");if(message.isBlank()||message.length()>1000)throw new IllegalArgumentException("Message must contain 1-1000 characters.");skills.sendMessage(uid,id,message);ok(x,Map.of("message","Message sent."));return;}}
            error(x,404,"Endpoint not found.");
        } catch(IllegalArgumentException e){error(x,400,e.getMessage());}
          catch(IllegalStateException e){error(x,502,e.getMessage());}
          catch(Exception e){e.printStackTrace();error(x,500,"Server error. Check the terminal for details.");}
    }
    private void register(HttpExchange x)throws Exception{
        requireMethod(x,"POST");Map<String,Object>b=body(x);String name=str(b,"name"),email=str(b,"email").toLowerCase(),pass=str(b,"password");
        if(name.length()<2||name.length()>60||!email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")||pass.length()<8||pass.length()>100)throw new IllegalArgumentException("Enter a name, valid email and password of at least 8 characters.");
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("INSERT INTO students(name,email,password_hash) VALUES(?,?,?)")){p.setString(1,name);p.setString(2,email);p.setString(3,PasswordUtil.hash(pass));p.executeUpdate();}
        catch(SQLException e){if(e.getMessage()!=null&&e.getMessage().toLowerCase().contains("unique"))throw new IllegalArgumentException("An account with this email already exists.");throw e;}
        loginWithCredentials(x,email,pass);
    }
    private void login(HttpExchange x)throws Exception{requireMethod(x,"POST");Map<String,Object>b=body(x);loginWithCredentials(x,str(b,"email").toLowerCase(),str(b,"password"));}
    private void loginWithCredentials(HttpExchange x,String email,String pass)throws Exception{
        int id;String name,hash;
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT id,name,password_hash FROM students WHERE email=?")){p.setString(1,email);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Incorrect email or password.");id=r.getInt(1);name=r.getString(2);hash=r.getString(3);}}
        if(!PasswordUtil.verify(pass,hash))throw new IllegalArgumentException("Incorrect email or password.");
        String token=sessions.create(id);x.getResponseHeaders().add("Set-Cookie","SKILLSESSION="+token+"; HttpOnly; SameSite=Lax; Path=/");
        ok(x,Map.of("id",id,"name",name,"email",email));
    }
    private void logout(HttpExchange x)throws IOException{sessions.remove(cookie(x,"SKILLSESSION"));x.getResponseHeaders().add("Set-Cookie","SKILLSESSION=; HttpOnly; SameSite=Lax; Path=/; Max-Age=0");ok(x,Map.of("message","Logged out."));}
    private void me(HttpExchange x,int id)throws Exception{
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT id,name,email FROM students WHERE id=?")){p.setInt(1,id);try(ResultSet r=p.executeQuery()){if(r.next())ok(x,Map.of("id",r.getInt(1),"name",r.getString(2),"email",r.getString(3)));}}
    }
}
