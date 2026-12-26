package com.bashabondhu.support.api;
import com.bashabondhu.support.domain.*;import jakarta.validation.constraints.*;import java.time.Instant;import java.util.*;
public final class SupportDtos{private SupportDtos(){}
 public record CategoryRequest(@NotBlank @Size(max=100)String name,@NotBlank @Pattern(regexp="[a-z0-9]+(?:-[a-z0-9]+)*") @Size(max=120)String slug,@Size(max=500)String description,@Min(0)int displayOrder,boolean active){}
 public record PriorityRequest(@NotBlank @Size(max=80)String name,@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{1,23}")String code,@Min(0)int sortOrder,@Min(1)@Max(10080)int responseTargetMinutes,boolean active){}
 public record AssignRequest(UUID agentId,@NotBlank @Size(max=500)String reason){}
 public record StatusRequest(@NotNull SupportTicketStatus status,@NotBlank @Size(max=500)String reason){}
 public record EscalateRequest(@NotBlank @Size(max=500)String reason){}
 public record Category(UUID id,String name,String slug,String description,int displayOrder,boolean active){}
 public record Priority(UUID id,String name,String code,int sortOrder,int responseTargetMinutes,boolean active){}
 public record History(UUID id,String actionType,String previousValue,String newValue,String reason,UUID actorId,Instant occurredAt){}
 public record Ticket(UUID id,String ticketReference,UUID requesterId,UUID bookingId,UUID categoryId,String categoryName,UUID priorityId,String priorityName,int responseTargetMinutes,String subject,String description,SupportTicketStatus status,UUID assignedAgentId,String assignedAgentName,boolean escalated,String escalationReason,Instant escalatedAt,Instant firstResponseAt,Instant resolvedAt,Instant createdAt,Instant updatedAt,List<History> history){}
 public record Summary(long total,long open,long inProgress,long waitingCustomer,long resolved,long escalated,long overdueFirstResponse,long averageResolutionMinutes){}
 public record AgentPerformance(UUID agentId,String name,long assigned,long open,long resolved,long averageResolutionMinutes){}
 public record Agent(UUID id,String name,String email){}
}
