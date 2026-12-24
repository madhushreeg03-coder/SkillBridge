package edu.college.skillshare.web;

import com.google.gson.Gson;
import com.sun.net.httpserver.*;
import edu.college.skillshare.security.SessionManager;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public abstract class HttpHandlerBase implements HttpHandler {
    protected static final Gson GSON = new Gson();
    protected final SessionManager sessions;
    protected HttpHandlerBase(SessionManager sessions){this.sessions=sessions;}
    protected Map<String,Object> body(HttpExchange x) throws IOException {
        try(InputStream in=x.getRequestBody();Reader r=new InputStreamReader(in,StandardCharsets.UTF_8)){
            Map<?,?> raw=GSON.fromJson(r,Map.class);Map<String,Object> result=new HashMap<>();
            if(raw!=null)raw.forEach((k,v)->result.put(String.valueOf(k),v));return result;
        } catch(RuntimeException e){throw new IOException("Invalid JSON body.");}
    }
    protected String str(Map<String,Object> m,String key){Object v=m.get(key);return v==null?"":String.valueOf(v).trim();}
    protected int number(Map<String,Object> m,String key){return (int)Double.parseDouble(String.valueOf(m.get(key)));}
    protected String cookie(HttpExchange x,String name){
        List<String> headers=x.getRequestHeaders().get("Cookie");if(headers==null)return null;
        for(String h:headers)for(String part:h.split(";")){String[] a=part.trim().split("=",2);if(a.length==2&&a[0].equals(name))return a[1];}return null;
    }
    protected Integer user(HttpExchange x){return sessions.getStudentId(cookie(x,"SKILLSESSION"));}
    protected void requireMethod(HttpExchange x,String method)throws IOException{if(!x.getRequestMethod().equals(method))throw new IllegalArgumentException("Method not allowed.");}
    protected void sendJson(HttpExchange x,int status,Object value)throws IOException{
        byte[] b=GSON.toJson(value).getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json; charset=UTF-8");x.getResponseHeaders().set("Cache-Control","no-store");x.sendResponseHeaders(status,b.length);try(OutputStream o=x.getResponseBody()){o.write(b);}
    }
    protected void sendJson(HttpExchange x,int status,String message,Object value)throws IOException{
        Map<String,Object> map=new LinkedHashMap<>();map.put("message",message);map.put("data",value);sendJson(x,status,map);
    }
    protected void ok(HttpExchange x,Object value)throws IOException{sendJson(x,200,value);}
    protected void error(HttpExchange x,int status,String message)throws IOException{sendJson(x,status,Map.of("error",message));}
}
