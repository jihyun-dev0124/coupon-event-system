package io.github.jihyundev.coupon_event_system.presentation;

import io.github.jihyundev.coupon_event_system.domain.coupon.service.CouponService;
import io.github.jihyundev.coupon_event_system.dto.request.CouponRegistRequestDto;
import io.github.jihyundev.coupon_event_system.dto.request.CouponSearchCondition;
import io.github.jihyundev.coupon_event_system.dto.response.CouponListRow;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/coupons")
public class CouponController {

    private final CouponService couponService;

    @GetMapping("/regist")
    public String regist(@ModelAttribute("form") CouponRegistRequestDto regit) {
        return "coupon/regist";
    }

    @PostMapping("/regist")
    public String regist(@Valid @ModelAttribute("form") CouponRegistRequestDto form, BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        if(bindingResult.hasErrors()) {
            return "coupon/regist";
        }

        couponService.save(form);

        redirectAttributes.addFlashAttribute("alertMsg", "쿠폰 등록이 완료되었습니다.");

        return "redirect:/coupons";
    }

    @GetMapping()
    public String coupons(CouponSearchCondition cond, @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable, Model model, Sort sort) {
        Page<CouponListRow> page = couponService.search(cond, pageable);
        model.addAttribute("coupons", page);
        model.addAttribute("cond", cond);
        return "coupon/list";
    }
}
