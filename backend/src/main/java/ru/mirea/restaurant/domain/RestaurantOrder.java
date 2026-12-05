package ru.mirea.restaurant.domain;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.*;

@Entity @Table(name="restaurant_orders")
public class RestaurantOrder extends RestaurantRecord {
    @Id @Column(name="api_id") private UUID id;
    @Column(name="id",insertable=false,updatable=false) private Integer legacyId;
    @Column(name="external_id",nullable=false,length=100) private String externalId;
    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="customer_uuid",referencedColumnName="api_id",nullable=false) private Customer customer;
    @Column(name="table_number",nullable=false) private int tableNumber;
    @Column(nullable=false,length=500) private String description;
    @Column(nullable=false,precision=10,scale=2) private BigDecimal total;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private OrderStatus status=OrderStatus.NEW;
    @Column(nullable=false) private boolean vip;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private Priority priority=Priority.LOW;
    @Column(nullable=false) private boolean archived;
    @ElementCollection
    @CollectionTable(name="order_tag",joinColumns=@JoinColumn(name="order_id",referencedColumnName="api_id"))
    @Column(name="tag",length=50,nullable=false) private Set<String> tags=new LinkedHashSet<>();
    protected RestaurantOrder() { }
    public RestaurantOrder(String code){id=UUID.randomUUID();externalId=code;}
    public UUID getId(){return id;}
    public Integer getLegacyId(){return legacyId;}
    public String getExternalId(){return externalId;}
    public void setExternalId(String v){externalId=v;}
    public Customer getCustomer(){return customer;}
    public void setCustomer(Customer v){customer=v;}
    public int getTableNumber(){return tableNumber;}
    public void setTableNumber(int v){tableNumber=v;}
    public String getDescription(){return description;}
    public void setDescription(String v){description=v;}
    public BigDecimal getTotal(){return total;}
    public void setTotal(BigDecimal v){total=v;}
    public OrderStatus getStatus(){return status;}
    public void setStatus(OrderStatus v){status=v;}
    public boolean isVip(){return vip;}
    public void setVip(boolean v){vip=v;}
    public Priority getPriority(){return priority;}
    public void setPriority(Priority v){priority=v;}
    public boolean isArchived(){return archived;}
    public void setArchived(boolean v){archived=v;}
    public Set<String> getTags(){return tags;}
    public void setTags(Set<String> v){tags=new LinkedHashSet<>(v);}
}
