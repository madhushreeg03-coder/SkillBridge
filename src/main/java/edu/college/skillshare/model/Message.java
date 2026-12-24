package edu.college.skillshare.model;

public class Message {
    private int id, senderId;
    private String senderName, body, createdAt;
    public Message(int id,int senderId,String senderName,String body,String createdAt){
        this.id=id;this.senderId=senderId;this.senderName=senderName;this.body=body;this.createdAt=createdAt;
    }
    public int getId(){return id;} public int getSenderId(){return senderId;}
    public String getSenderName(){return senderName;} public String getBody(){return body;} public String getCreatedAt(){return createdAt;}
}
