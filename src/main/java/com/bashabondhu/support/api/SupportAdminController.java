package com.bashabondhu.support.api;
import com.bashabondhu.support.api.SupportDtos.*;import com.bashabondhu.support.application.SupportManagementService;import com.bashabondhu.support.domain.SupportTicketStatus;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.util.*;import org.springframework.data.domain.*;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.validation.annotation.Validated;import org.springframework.web.bind.annotation.*;
@Validated @RestController @RequestMapping("/api/v1/admin/support") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_SUPPORT_MANAGE')")
public class SupportAdminController{
 private final SupportManagementService support;public SupportAdminController(SupportManagementService support){this.support=support;}
 @GetMapping("/summary")public Summary summary(){return support.summary();}
 @GetMapping("/tickets")public Page<Ticket> tickets(@RequestParam(required=false)String query,@RequestParam(required=false)SupportTicketStatus status,@RequestParam(required=false)UUID categoryId,@RequestParam(required=false)UUID priorityId,@RequestParam(required=false)Boolean escalated,@RequestParam(defaultValue="0")@Min(0)int page,@RequestParam(defaultValue="20")@Min(1)@Max(100)int size){return support.tickets(query,status,categoryId,priorityId,escalated,PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"))));}
 @GetMapping("/tickets/{id}")public Ticket ticket(@PathVariable UUID id){return support.detail(id);}
 @PatchMapping("/tickets/{id}/assignment")public Ticket assign(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody AssignRequest req,jakarta.servlet.http.HttpServletRequest http){return support.assign(actor,id,req,http.getRemoteAddr());}
 @PatchMapping("/tickets/{id}/status")public Ticket status(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody StatusRequest req,jakarta.servlet.http.HttpServletRequest http){return support.changeStatus(actor,id,req,http.getRemoteAddr());}
 @PatchMapping("/tickets/{id}/escalate")public Ticket escalate(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody EscalateRequest req,jakarta.servlet.http.HttpServletRequest http){return support.escalate(actor,id,req,http.getRemoteAddr());}
 @GetMapping("/categories")public List<Category> categories(){return support.categories();}
 @PostMapping("/categories")public Category createCategory(@AuthenticationPrincipal UUID actor,@Valid@RequestBody CategoryRequest req,jakarta.servlet.http.HttpServletRequest http){return support.saveCategory(actor,null,req,http.getRemoteAddr());}
 @PutMapping("/categories/{id}")public Category updateCategory(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody CategoryRequest req,jakarta.servlet.http.HttpServletRequest http){return support.saveCategory(actor,id,req,http.getRemoteAddr());}
 @GetMapping("/priorities")public List<Priority> priorities(){return support.priorities();}
 @PostMapping("/priorities")public Priority createPriority(@AuthenticationPrincipal UUID actor,@Valid@RequestBody PriorityRequest req,jakarta.servlet.http.HttpServletRequest http){return support.savePriority(actor,null,req,http.getRemoteAddr());}
 @PutMapping("/priorities/{id}")public Priority updatePriority(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid@RequestBody PriorityRequest req,jakarta.servlet.http.HttpServletRequest http){return support.savePriority(actor,id,req,http.getRemoteAddr());}
 @GetMapping("/agents")public List<Agent> agents(){return support.agents().stream().map(u->new Agent(u.getId(),u.getFullName(),u.getEmail())).toList();}
 @GetMapping("/performance")public List<AgentPerformance> performance(){return support.performance();}
}
