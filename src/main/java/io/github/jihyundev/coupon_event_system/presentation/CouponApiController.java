package io.github.jihyundev.coupon_event_system.presentation;

import io.github.jihyundev.coupon_event_system.domain.coupon.service.CouponService;
import io.github.jihyundev.coupon_event_system.dto.response.CouponDownloadResponse;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/coupon/api")
public class CouponApiController {

    private final CouponService couponService;

    @PostMapping("/{couponId}/download")
    public ResponseEntity<CouponDownloadResponse> download(@PathVariable String couponId, @RequestParam @NotNull Long memberId) {
        CouponDownloadResponse response = couponService.requestDownload(couponId, memberId);
        return ResponseEntity.status(response.httpStatus()).body(response);
    }

    @PostMapping("/{couponId}/download_rdb")
    public ResponseEntity<CouponDownloadResponse> downloadRdb(@PathVariable String couponId, @RequestParam @NotNull Long memberId) {
        CouponDownloadResponse response = couponService.requestDownloadRdb(couponId, memberId);
        return ResponseEntity.status(response.httpStatus()).body(response);
    }
}
