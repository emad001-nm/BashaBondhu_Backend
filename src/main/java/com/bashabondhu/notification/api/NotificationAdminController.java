package com.bashabondhu.notification.api;

import com.bashabondhu.notification.api.NotificationDtos.*;import com.bashabondhu.notification.application.NotificationManagementService;import com.bashabondhu.notification.domain.*;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.util.*;import org.springframework.data.domain.*;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.validation.annotation.Validated;import org.springframework.web.bind.annotation.*;
import org.springframework.cache.annotation.CacheEvict;
@Validated @RestController @RequestMapping("/api/v1/admin/notifications") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_NOTIFICATION_MANAGE')")
public class NotificationAdminController{
 private final NotificationManagementService notifications;public NotificationAdminController(NotificationManagementService notifications){this.notifications=notifications;}
 @GetMapping("/summary")public Summary summary(){return notifications.summary();}
 @GetMapping("/capabilities")public List<ChannelCapability> capabilities(){return notifications.capabilities();}
 @GetMapping("/rules")public List<Rule> rules(){return notifications.listRules();}
 @PutMapping("/rules")public Rule rule(@AuthenticationPrincipal UUID actor,@Valid@RequestBody RuleRequest request,jakarta.servlet.http.HttpServletRequest http){return notifications.setRule(actor,request,http.getRemoteAddr());}
 @GetMapping("/templates")public List<Template> templates(){return notifications.listTemplates();}
 @PostMapping("/templates")public Template createTemplate(@AuthenticationPrincipal UUID actor,@Valid@RequestBody TemplateRequest request,jakarta.servlet.http.HttpServletRequest http){return notifications.saveTemplate(actor,null,request,http.getRemoteAddr());}
 @PutMapping("/templates/{id}")public Template updateTemplate(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody TemplateRequest request,jakarta.servlet.http.HttpServletRequest http){return notifications.saveTemplate(actor,id,request,http.getRemoteAddr());}
 @GetMapping("/announcements")public Page<Announcement> announcements(@RequestParam(required=false)String query,@RequestParam(required=false)AnnouncementStatus status,@RequestParam(defaultValue="0")@Min(0)int page,@RequestParam(defaultValue="20")@Min(1)@Max(100)int size){return notifications.listAnnouncements(query,status,PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"))));}
 @PostMapping("/announcements") @CacheEvict(cacheNames="public-homepage-meta") public Announcement create(@AuthenticationPrincipal UUID actor,@Valid@RequestBody AnnouncementRequest request,jakarta.servlet.http.HttpServletRequest http){return notifications.createAnnouncement(actor,request,http.getRemoteAddr());}
 @PutMapping("/announcements/{id}") @CacheEvict(cacheNames="public-homepage-meta") public Announcement update(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody AnnouncementRequest request,jakarta.servlet.http.HttpServletRequest http){return notifications.updateAnnouncement(actor,id,request,http.getRemoteAddr());}
 @PatchMapping("/announcements/{id}/publish") @CacheEvict(cacheNames="public-homepage-meta") public Announcement publish(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,jakarta.servlet.http.HttpServletRequest http){return notifications.publish(actor,id,http.getRemoteAddr());}
 @PatchMapping("/announcements/{id}/archive") @CacheEvict(cacheNames="public-homepage-meta") public Announcement archive(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody ArchiveRequest request,jakarta.servlet.http.HttpServletRequest http){return notifications.archive(actor,id,request.reason(),http.getRemoteAddr());}
 @GetMapping("/deliveries")public Page<Delivery> deliveries(@RequestParam(required=false)NotificationDeliveryStatus status,@RequestParam(required=false)NotificationChannel channel,@RequestParam(defaultValue="0")@Min(0)int page,@RequestParam(defaultValue="20")@Min(1)@Max(100)int size){return notifications.listDeliveries(status,channel,PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"))));}
 public record ArchiveRequest(@NotBlank @Size(max=500)String reason){}
}
