package edu.college.skillshare.web;

import com.sun.net.httpserver.*;
import java.io.*;
import java.nio.file.*;

public class StaticHandler implements HttpHandler {
    private final Path root;
    public StaticHandler(Path root){this.root=root.toAbsolutePath().normalize();}
    @Override public void handle(HttpExchange x)throws IOException{
        String path=x.getRequestURI().getPath();if(path.equals("/"))path="/index.html";
        Path file=root.resolve(path.substring(1)).normalize();
        if(!file.startsWith(root)||!Files.exists(file)||Files.isDirectory(file)){x.sendResponseHeaders(404,-1);return;}
        String type=Files.probeContentType(file);if(type==null)type="application/octet-stream";
        if(file.toString().endsWith(".js"))type="application/javascript; charset=UTF-8";
        if(file.toString().endsWith(".css"))type="text/css; charset=UTF-8";
        x.getResponseHeaders().set("Content-Type",type);byte[] data=Files.readAllBytes(file);x.sendResponseHeaders(200,data.length);try(OutputStream o=x.getResponseBody()){o.write(data);}
    }
}
