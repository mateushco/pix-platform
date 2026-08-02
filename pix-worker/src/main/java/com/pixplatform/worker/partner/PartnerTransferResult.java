package com.pixplatform.worker.partner;

public record PartnerTransferResult(
        boolean success,
        String partnerReference,
        String message
) {
    public static PartnerTransferResult ok(String partnerReference) {
        return new PartnerTransferResult(true, partnerReference, "Transferência aceita");
    }

    public static PartnerTransferResult failed(String message) {
        return new PartnerTransferResult(false, null, message);
    }
}
