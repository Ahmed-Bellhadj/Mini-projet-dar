package com.campusflow.model;
import java.time.*;
public record Incident(long id,String title,String description,String category,long locationId,String location,IncidentPriority priority,IncidentStatus status,long createdBy,Long assignedTo,Instant createdAt,Instant updatedAt,Instant resolvedAt) {}
