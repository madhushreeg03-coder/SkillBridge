package edu.college.skillshare.model;

public class Skill {
    private int id, ownerId;
    private String name, description, ownerName;
    public Skill(int id, int ownerId, String name, String description, String ownerName) {
        this.id=id; this.ownerId=ownerId; this.name=name; this.description=description; this.ownerName=ownerName;
    }
    public int getId(){return id;} public int getOwnerId(){return ownerId;}
    public String getName(){return name;} public String getDescription(){return description;}
    public String getOwnerName(){return ownerName;}
}
