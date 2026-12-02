package com.noidafibre.telecom.security;

import com.noidafibre.telecom.repository.ComplaintRepository;
import com.noidafibre.telecom.repository.RechargeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component("bola")
@RequiredArgsConstructor
public class BolaSecurityService {

    private final RechargeRepository rechargeRepository;
    private final ComplaintRepository complaintRepository;

    public boolean isSubscriberOwner(Authentication auth, Long subscriberId) {
        AppUserPrincipal principal = extractPrincipal(auth);
        if (principal == null || principal.getSubscriberId() == null || subscriberId == null) {
            return false;
        }
        return Objects.equals(principal.getSubscriberId(), subscriberId);
    }

    public boolean isRechargeOwner(Authentication auth, Long rechargeId) {
        AppUserPrincipal principal = extractPrincipal(auth);
        if (principal == null || principal.getSubscriberId() == null || rechargeId == null) {
            return false;
        }
        return rechargeRepository.findById(rechargeId)
                .map(r -> Objects.equals(r.getSubscriber().getId(), principal.getSubscriberId()))
                .orElse(false);
    }

    public boolean isComplaintOwner(Authentication auth, Long complaintId) {
        AppUserPrincipal principal = extractPrincipal(auth);
        if (principal == null || principal.getSubscriberId() == null || complaintId == null) {
            return false;
        }
        return complaintRepository.findByIdAndDeletedAtIsNull(complaintId)
                .map(c -> Objects.equals(c.getSubscriber().getId(), principal.getSubscriberId()))
                .orElse(false);
    }

    private static AppUserPrincipal extractPrincipal(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        Object principal = auth.getPrincipal();
        return principal instanceof AppUserPrincipal p ? p : null;
    }
}
