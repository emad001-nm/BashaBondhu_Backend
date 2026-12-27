package com.bashabondhu.booking.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.api.BookingEvidenceRequest;
import com.bashabondhu.booking.api.BookingEvidenceView;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingEvidence;
import com.bashabondhu.booking.domain.BookingEvidenceStage;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingEvidenceRepository;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.provider.application.CloudinaryPrivateStorage;
import java.text.Normalizer;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingEvidenceService {
    private final BookingRepository bookings;
    private final BookingEvidenceRepository evidence;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final CloudinaryPrivateStorage storage;
    public BookingEvidenceService(BookingRepository bookings,BookingEvidenceRepository evidence,UserAccountRepository users,
            AdminAuditRepository audits,CloudinaryPrivateStorage storage){this.bookings=bookings;this.evidence=evidence;this.users=users;this.audits=audits;this.storage=storage;}

    @Transactional public UploadUrl initiate(UUID providerId,UUID bookingId,BookingEvidenceRequest request,String remote){
        var user=users.findById(providerId).filter(u->u.getRole()==Role.PROVIDER&&u.getStatus()==AccountStatus.ACTIVE).orElseThrow(()->new NotFoundException("Provider not found."));
        Booking booking=bookings.findById(bookingId).filter(b->providerId.equals(b.getProviderId())).orElseThrow(()->new NotFoundException("Booking not found."));
        boolean inStage=request.stage()==BookingEvidenceStage.BEFORE_SERVICE&&booking.getStatus()==BookingStatus.ARRIVED||request.stage()==BookingEvidenceStage.AFTER_SERVICE&&booking.getStatus()==BookingStatus.IN_PROGRESS;
        if(!inStage)throw new ConflictException("Evidence cannot be uploaded at this booking stage.");
        String filename=Normalizer.normalize(request.filename(),Normalizer.Form.NFKC).replaceAll("[/\\\\\\p{Cntrl}]","_");
        String key=storage.keyWithExtension("booking-evidence/"+bookingId+"/"+request.stage().name().toLowerCase()+"/"+UUID.randomUUID(),request.contentType());
        BookingEvidence item=evidence.save(new BookingEvidence(bookingId,providerId,request.stage(),key,filename,request.contentType(),request.sizeBytes()));
        String url=storage.uploadUrl(key,request.contentType());
        audits.save(new AdminAuditRecord(user.getId(),"BOOKING_EVIDENCE_UPLOAD_URL_CREATED","BOOKING_EVIDENCE",item.getId().toString(),null,request.stage().name(),remote));
        return new UploadUrl(item.getId(),url,3600);
    }
    @Transactional(readOnly=true) public List<BookingEvidenceView> list(UUID actor,UUID bookingId){
        Booking booking=bookings.findById(bookingId).orElseThrow(()->new NotFoundException("Booking not found."));
        var user=users.findById(actor).filter(u->u.getStatus()==AccountStatus.ACTIVE).orElseThrow(()->new NotFoundException("Account not found."));
        if(user.getRole()!=Role.ADMIN&&!actor.equals(booking.getCustomerId())&&!actor.equals(booking.getProviderId()))throw new NotFoundException("Booking not found.");
        return evidence.findByBookingIdOrderByUploadedAtAsc(bookingId).stream().map(this::view).toList();
    }
    @Transactional public List<BookingEvidenceView> adminList(UUID actor,UUID bookingId,String remote){
        bookings.findById(bookingId).orElseThrow(()->new NotFoundException("Booking not found."));
        users.findById(actor).filter(u->u.getStatus()==AccountStatus.ACTIVE).orElseThrow(()->new NotFoundException("Account not found."));
        List<BookingEvidence> items=evidence.findByBookingIdOrderByUploadedAtAsc(bookingId);
        items.forEach(item->audits.save(new AdminAuditRecord(actor,"BOOKING_EVIDENCE_METADATA_ACCESSED","BOOKING_EVIDENCE",item.getId().toString(),null,item.getStage().name(),remote)));
        return items.stream().map(this::view).toList();
    }
    @Transactional(noRollbackFor=RuntimeException.class) public Preview previewAdmin(UUID actor,UUID id,String remote){
        BookingEvidence item=evidence.findById(id).orElseThrow(()->new NotFoundException("Booking evidence not found."));
        bookings.findById(item.getBookingId()).orElseThrow(()->new NotFoundException("Booking not found."));
        users.findById(actor).filter(u->u.getStatus()==AccountStatus.ACTIVE).orElseThrow(()->new NotFoundException("Account not found."));
        audits.save(new AdminAuditRecord(actor,"BOOKING_EVIDENCE_ACCESSED","BOOKING_EVIDENCE",id.toString(),null,item.getStage().name(),remote));
        return new Preview(storage.download(item.getStorageKey()),item.getContentType(),item.getOriginalFilename());
    }
    @Transactional(noRollbackFor=RuntimeException.class) public Preview preview(UUID actor,UUID id,String remote){
        BookingEvidence item=evidence.findById(id).orElseThrow(()->new NotFoundException("Booking evidence not found."));
        list(actor,item.getBookingId());
        audits.save(new AdminAuditRecord(actor,"BOOKING_EVIDENCE_ACCESSED","BOOKING_EVIDENCE",id.toString(),null,item.getStage().name(),remote));
        return new Preview(storage.download(item.getStorageKey()),item.getContentType(),item.getOriginalFilename());
    }
    public boolean exists(UUID bookingId,BookingEvidenceStage stage){return evidence.existsByBookingIdAndStage(bookingId,stage);}
    private BookingEvidenceView view(BookingEvidence item){return new BookingEvidenceView(item.getId(),item.getBookingId(),item.getUploadedBy(),item.getStage(),item.getOriginalFilename(),item.getContentType(),item.getSizeBytes(),item.getUploadedAt());}
    public record UploadUrl(UUID evidenceId,String uploadUrl,int expiresInSeconds){}
    public record Preview(byte[] content,String contentType,String filename){}
}
