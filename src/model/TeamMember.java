package model;

import exceptions.InvalidInputException;

// A member of a rescue team
public class TeamMember extends Person {

    private String memberId;
    private TeamRole memberRole;

    public TeamMember(String name, String contactNumber, String memberId, TeamRole memberRole) {
        super(name, contactNumber);
        if (memberRole == null) {
            throw new InvalidInputException("A team member needs a role");
        }
        this.memberId = memberId;
        this.memberRole = memberRole;
    }

    public String getMemberId() {
        return memberId;
    }

    public TeamRole getMemberRole() {
        return memberRole;
    }

    @Override
    public String getRole() {
        return memberRole.toString();
    }
}
