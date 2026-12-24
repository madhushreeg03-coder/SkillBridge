package edu.college.skillshare.model;

public class CourseRequest {
    private int id, skillId, requesterId;
    private String status, skillName, requesterName, ownerName;
    public CourseRequest(int id,int skillId,int requesterId,String status,String skillName,String requesterName,String ownerName){
        this.id=id;this.skillId=skillId;this.requesterId=requesterId;this.status=status;this.skillName=skillName;this.requesterName=requesterName;this.ownerName=ownerName;
    }
    public int getId(){return id;} public int getSkillId(){return skillId;} public int getRequesterId(){return requesterId;}
    public String getStatus(){return status;} public String getSkillName(){return skillName;}
    public String getRequesterName(){return requesterName;} public String getOwnerName(){return ownerName;}
}
