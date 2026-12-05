package ru.mirea.restaurant.domain;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Общие поля совместимы с TIMESTAMP из КР1. */
@MappedSuperclass
public abstract class RestaurantRecord {
    @Column(name="created_at",nullable=false,updatable=false) private LocalDateTime createdAt;
    @Column(name="updated_at",nullable=false) private LocalDateTime updatedAt;
    @Version private long version;
    @PrePersist protected void createTime() { if(createdAt==null) createdAt=LocalDateTime.now(); updatedAt=LocalDateTime.now(); }
    @PreUpdate protected void updateTime() { updatedAt=LocalDateTime.now(); }
    public LocalDateTime getCreatedAt(){return createdAt;}
    public LocalDateTime getUpdatedAt(){return updatedAt;}
    public long getVersion(){return version;}
}
