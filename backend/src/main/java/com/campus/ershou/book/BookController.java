package com.campus.ershou.book;

import com.campus.ershou.book.dto.BookDisputeRequest;
import com.campus.ershou.book.dto.BookPriceRangeRequest;
import com.campus.ershou.book.dto.CreateAssessmentRequest;
import com.campus.ershou.book.dto.PublishBookRequest;
import com.campus.ershou.common.api.ApiResponse;
import com.campus.ershou.common.security.LoginUser;
import com.campus.ershou.common.web.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class BookController {

    private final BookAssessmentService assessments;
    private final BookPublishService books;
    private final BookDisputeService disputes;

    public BookController(BookAssessmentService assessments, BookPublishService books, BookDisputeService disputes) {
        this.assessments = assessments;
        this.books = books;
        this.disputes = disputes;
    }

    @PostMapping("/api/books/assessments")
    public ApiResponse<Map<String, Object>> create(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody CreateAssessmentRequest request
    ) {
        return ApiResponse.ok(assessments.create(loginUser.userId(), request));
    }

    @GetMapping("/api/books/assessments/{assessmentId}")
    public ApiResponse<Map<String, Object>> get(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable long assessmentId
    ) {
        return ApiResponse.ok(assessments.get(loginUser.userId(), assessmentId));
    }

    @PostMapping("/api/books/price-range")
    public ApiResponse<Map<String, Object>> priceRange(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody BookPriceRangeRequest request
    ) {
        return ApiResponse.ok(books.priceRange(loginUser.userId(), request.title(), request.grade()));
    }

    @PostMapping("/api/books/goods")
    public ApiResponse<Map<String, Object>> publish(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody PublishBookRequest request
    ) {
        return ApiResponse.ok(books.publish(loginUser.userId(), request));
    }

    @DeleteMapping("/api/books/goods/{goodsId}/images/{fileId}")
    public ApiResponse<Map<String, Object>> removeImage(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable long goodsId,
            @PathVariable String fileId
    ) {
        return ApiResponse.ok(books.removeImage(loginUser.userId(), goodsId, fileId));
    }

    @PostMapping("/api/orders/{orderId}/book-disputes")
    public ApiResponse<Map<String, Object>> dispute(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable long orderId,
            @Valid @RequestBody BookDisputeRequest request,
            HttpServletRequest httpRequest
    ) {
        return ApiResponse.ok(disputes.open(loginUser.userId(), orderId, request, ClientIp.resolve(httpRequest)));
    }

    @GetMapping("/api/orders/{orderId}/book-disputes")
    public ApiResponse<Map<String, Object>> disputeOf(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable long orderId,
            HttpServletRequest httpRequest
    ) {
        return ApiResponse.ok(disputes.get(loginUser.userId(), orderId, ClientIp.resolve(httpRequest)));
    }
}
