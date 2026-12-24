package edu.college.skillshare.service;

import edu.college.skillshare.model.*;
import java.util.List;

public interface SkillService {
    void addSkill(int ownerId, String name, String description) throws Exception;
    List<Skill> browseSkills(int currentStudentId) throws Exception;
    void requestSkill(int requesterId, int skillId) throws Exception;
    List<CourseRequest> incoming(int ownerId) throws Exception;
    List<CourseRequest> mine(int requesterId) throws Exception;
    void updateRequest(int ownerId, int requestId, String status) throws Exception;
    List<CourseRequest> acceptedFor(int studentId) throws Exception;
    List<Message> messages(int studentId, int requestId) throws Exception;
    void sendMessage(int studentId, int requestId, String body) throws Exception;
}
