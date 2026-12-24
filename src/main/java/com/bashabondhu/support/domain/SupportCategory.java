package com.bashabondhu.support.domain;

import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="support_categories",uniqueConstraints=@UniqueConstraint(name="uk_support_category_slug",columnNames="slug"),indexes=@Index(name="ix_support_category_active_order",columnList="active,display_order"))
public class SupportCategory{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(nullable=false,length=100)private String name;
 @Column(nullable=false,unique=true,length=120)private String slug;
 @Column(length=500)private String description;
 @Column(name="display_order",nullable=false)private int displayOrder;
 @Column(nullable=false)private boolean active;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected SupportCategory(){}
 public SupportCategory(String name,String slug,String description,int order,boolean active){update(name,slug,description,order,active);}
 public void update(String name,String slug,String description,int order,boolean active){if(name==null||name.isBlank()||name.length()>100||slug==null||!slug.matches("[a-z0-9]+(?:-[a-z0-9]+)*")||slug.length()>120||order<0)throw new IllegalArgumentException("Category name, lowercase slug and non-negative order are required.");this.name=name.trim();this.slug=slug;this.description=description==null?null:description.trim();displayOrder=order;this.active=active;updatedAt=Instant.now();}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}public UUID getId(){return id;}public String getName(){return name;}public String getSlug(){return slug;}public String getDescription(){return description;}public int getDisplayOrder(){return displayOrder;}public boolean isActive(){return active;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
