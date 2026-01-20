package io.github.jihyundev.coupon_event_system.dto.response;

import org.springframework.http.HttpStatus;

public record CouponDownloadResponse (
        String result,
        String message,
        String requestId
){
     public static CouponDownloadResponse accepted(String requestId) {
         return new CouponDownloadResponse("ACCEPTED", "쿠폰 발급이 완료되었습니다.",requestId);
     }

     public static CouponDownloadResponse soldout() {
         return new CouponDownloadResponse("SOLDOUT", "쿠폰이 전부 소진되었습니다.", null);
     }

     public static CouponDownloadResponse expired() {
         return new CouponDownloadResponse("EXPIRED", "발급 기간이 아닙니다.", null);
     }

     public static CouponDownloadResponse alreadyExpired() {
         return new CouponDownloadResponse("ALREADY_EXPIRED", "이미 발급된 쿠폰입니다.", null);
     }

    public static CouponDownloadResponse failed(String code, String msg) {
         return new CouponDownloadResponse("FAILED", code + ": " + msg, null);
    }

    public int httpStatus() {
         return switch (result) {
             case "ACCEPTED" -> HttpStatus.ACCEPTED.value(); //202
             case "SOLDOUT" -> HttpStatus.CONFLICT.value(); //409
             case "EXPIRED" -> HttpStatus.GONE.value(); //410
             case "ALREADY_EXPIRED" -> HttpStatus.CONFLICT.value(); //409
             default -> HttpStatus.INTERNAL_SERVER_ERROR.value(); //500
         };
    }
}
