package com.bashabondhu.support.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="support_priorities",uniqueConstraints=@UniqueConstraint(name="uk_support_priority_code",columnNames="code"),indexes=@Index(name="ix_support_priority_active_order",columnList="active,sort_order"))
public class SupportPriority{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(nullable=false,length=80)private String name;
 @Column(nullable=false,unique=true,length=24)private String code;
 @Column(name="sort_order",nullable=false)private int sortOrder;
 @Column(name="response_target_minutes",nullable=false)private int responseTargetMinutes;
 @Column(nullable=false)private boolean active;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected SupportPriority(){}
 public SupportPriority(String name,String code,int order,int target,boolean active){update(name,code,order,target,active);}
 public void update(String name,String code,int order,int target,boolean active){if(name==null||name.isBlank()||name.length()>80||code==null||!code.matches("[A-Z][A-Z0-9_]{1,23}")||order<0||target<1||target>10080)throw new IllegalArgumentException("Priority requires a name, uppercase code, non-negative order and response target from 1 to 10080 minutes.");this.name=name.trim();this.code=code;sortOrder=order;responseTargetMinutes=target;this.active=active;updatedAt=Instant.now();}
 public UUID getId(){return id;}public String getName(){return name;}public String getCode(){return code;}public int getSortOrder(){return sortOrder;}public int getResponseTargetMinutes(){return responseTargetMinutes;}public boolean isActive(){return active;}public Instant getUpdatedAt(){return updatedAt;}
}
