package ru.mirea.restaurant.domain;
import jakarta.persistence.*;
import java.util.UUID;

@Entity @Table(name="customers")
public class Customer extends RestaurantRecord {
    @Id @Column(name="api_id") private UUID id;
    @Column(name="id",insertable=false,updatable=false) private Integer legacyId;
    @Column(nullable=false,length=100) private String name;
    @Column(nullable=false,unique=true,length=12) private String phone;
    @Column(nullable=false) private boolean active=true;
    protected Customer() { }
    public Customer(String name,String phone) { id=UUID.randomUUID(); this.name=name; this.phone=phone; }
    public UUID getId(){return id;}
    public Integer getLegacyId(){return legacyId;}
    public String getName(){return name;}
    public void setName(String v){name=v;}
    public String getPhone(){return phone;}
    public void setPhone(String v){phone=v;}
    public boolean isActive(){return active;}
    public void setActive(boolean v){active=v;}
}
