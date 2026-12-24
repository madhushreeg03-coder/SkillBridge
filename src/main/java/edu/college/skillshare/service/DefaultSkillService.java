package edu.college.skillshare.service;

import edu.college.skillshare.Database;
import edu.college.skillshare.model.*;
import java.sql.*;
import java.util.*;

public class DefaultSkillService implements SkillService {
    @Override public void addSkill(int ownerId,String name,String description) throws Exception {
        try(Connection c=Database.getConnection(); PreparedStatement p=c.prepareStatement("INSERT INTO skills(owner_id,name,description) VALUES(?,?,?)")){
            p.setInt(1,ownerId);p.setString(2,name);p.setString(3,description);p.executeUpdate();
        }
    }
    @Override public List<Skill> browseSkills(int current) throws Exception {
        List<Skill> out=new ArrayList<>();
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT s.id,s.owner_id,s.name,s.description,st.name owner FROM skills s JOIN students st ON st.id=s.owner_id WHERE s.owner_id<>? ORDER BY s.id DESC")){
            p.setInt(1,current);try(ResultSet r=p.executeQuery()){while(r.next())out.add(new Skill(r.getInt("id"),r.getInt("owner_id"),r.getString("name"),r.getString("description"),r.getString("owner")));}
        }return out;
    }
    @Override public void requestSkill(int requester,int skill) throws Exception {
        try(Connection c=Database.getConnection()){
            try(PreparedStatement p=c.prepareStatement("SELECT owner_id FROM skills WHERE id=?")){p.setInt(1,skill);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Skill not found.");if(r.getInt(1)==requester)throw new IllegalArgumentException("You cannot request your own skill.");}}
            try(PreparedStatement p=c.prepareStatement("INSERT INTO course_requests(skill_id,requester_id) VALUES(?,?)")){p.setInt(1,skill);p.setInt(2,requester);p.executeUpdate();}
            catch(SQLException e){if(e.getMessage()!=null&&e.getMessage().toLowerCase().contains("unique"))throw new IllegalArgumentException("You have already requested this skill.");throw e;}
        }
    }
    private List<CourseRequest> requestList(String sql,int id) throws Exception {
        List<CourseRequest> out=new ArrayList<>();
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,id);try(ResultSet r=p.executeQuery()){while(r.next())out.add(new CourseRequest(r.getInt("id"),r.getInt("skill_id"),r.getInt("requester_id"),r.getString("status"),r.getString("skill"),r.getString("requester"),r.getString("owner")));}}
        return out;
    }
    private static final String SELECT="SELECT cr.id,cr.skill_id,cr.requester_id,cr.status,s.name skill,req.name requester,own.name owner FROM course_requests cr JOIN skills s ON s.id=cr.skill_id JOIN students req ON req.id=cr.requester_id JOIN students own ON own.id=s.owner_id ";
    @Override public List<CourseRequest> incoming(int owner) throws Exception{return requestList(SELECT+"WHERE s.owner_id=? ORDER BY cr.id DESC",owner);}
    @Override public List<CourseRequest> mine(int requester) throws Exception{return requestList(SELECT+"WHERE cr.requester_id=? ORDER BY cr.id DESC",requester);}
    @Override public void updateRequest(int owner,int requestId,String status) throws Exception {
        if(!status.equals("ACCEPTED")&&!status.equals("REJECTED"))throw new IllegalArgumentException("Invalid status.");
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("UPDATE course_requests SET status=? WHERE id=? AND status='PENDING' AND skill_id IN (SELECT id FROM skills WHERE owner_id=?)")){
            p.setString(1,status);p.setInt(2,requestId);p.setInt(3,owner);if(p.executeUpdate()!=1)throw new IllegalArgumentException("Request not found, not pending, or you are not its owner.");
        }
    }
    @Override public List<CourseRequest> acceptedFor(int student) throws Exception {
        List<CourseRequest> out=new ArrayList<>();
        String sql=SELECT+"WHERE cr.status='ACCEPTED' AND (cr.requester_id=? OR s.owner_id=?) ORDER BY cr.id DESC";
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){
            p.setInt(1,student);p.setInt(2,student);
            try(ResultSet r=p.executeQuery()){while(r.next())out.add(new CourseRequest(r.getInt("id"),r.getInt("skill_id"),r.getInt("requester_id"),r.getString("status"),r.getString("skill"),r.getString("requester"),r.getString("owner")));}
        } return out;
    }
    @Override public List<Message> messages(int student,int request) throws Exception {
        List<Message> out=new ArrayList<>();
        String access="SELECT cr.id FROM course_requests cr JOIN skills s ON s.id=cr.skill_id WHERE cr.id=? AND cr.status='ACCEPTED' AND (cr.requester_id=? OR s.owner_id=?)";
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(access)){
            p.setInt(1,request);p.setInt(2,student);p.setInt(3,student);
            try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Chat is unavailable for this account or request.");}
        }
        String sql="SELECT m.id,m.sender_id,st.name sender,m.body,m.created_at FROM messages m JOIN students st ON st.id=m.sender_id WHERE m.request_id=? AND EXISTS (SELECT 1 FROM course_requests cr JOIN skills s ON s.id=cr.skill_id WHERE cr.id=m.request_id AND cr.status='ACCEPTED' AND (cr.requester_id=? OR s.owner_id=?)) ORDER BY m.id";
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,request);p.setInt(2,student);p.setInt(3,student);try(ResultSet r=p.executeQuery()){while(r.next())out.add(new Message(r.getInt("id"),r.getInt("sender_id"),r.getString("sender"),r.getString("body"),r.getString("created_at")));}}
        // A missing/unauthorized conversation returns no messages; sendMessage independently enforces access.
        return out;
    }
    @Override public void sendMessage(int student,int request,String body) throws Exception {
        String check="SELECT cr.id FROM course_requests cr JOIN skills s ON s.id=cr.skill_id WHERE cr.id=? AND cr.status='ACCEPTED' AND (cr.requester_id=? OR s.owner_id=?)";
        try(Connection c=Database.getConnection()){
            try(PreparedStatement p=c.prepareStatement(check)){p.setInt(1,request);p.setInt(2,student);p.setInt(3,student);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Chat is unavailable for this account or request.");}}
            try(PreparedStatement p=c.prepareStatement("INSERT INTO messages(request_id,sender_id,body) VALUES(?,?,?)")){p.setInt(1,request);p.setInt(2,student);p.setString(3,body);p.executeUpdate();}
        }
    }
}
