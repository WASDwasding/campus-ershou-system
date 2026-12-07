package com.campus.ershou.book;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Collection;
import java.util.List;

@Mapper
public interface BookMapper {

    String ASSESSMENT_COLUMNS = """
            id, seller_id, book_kind, title, status, grade, confidence, low_confidence, grade_capped,
            cap_reason, blank_page, model_version, hint, inspected_by, inspected_at, inspect_note,
            created_at, finished_at
            """;

    @Insert("""
            INSERT INTO book_assessments (
                seller_id, book_kind, title, status, low_confidence, grade_capped, blank_page
            ) VALUES (
                #{sellerId}, #{bookKind}, #{title}, #{status}, #{lowConfidence}, #{gradeCapped}, #{blankPage}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertAssessment(BookAssessment row);

    @Update("""
            UPDATE book_assessments
            SET status = #{status},
                grade = #{grade},
                confidence = #{confidence},
                low_confidence = #{lowConfidence},
                grade_capped = #{gradeCapped},
                cap_reason = #{capReason},
                blank_page = #{blankPage},
                model_version = #{modelVersion},
                hint = #{hint},
                finished_at = #{finishedAt}
            WHERE id = #{id}
            """)
    int updateResult(BookAssessment row);

    @Select("SELECT " + ASSESSMENT_COLUMNS + " FROM book_assessments WHERE id = #{id}")
    BookAssessment findAssessment(long id);

    @Insert("""
            INSERT INTO book_assessment_photos (assessment_id, file_id, role, sort)
            VALUES (#{assessmentId}, #{fileId}, #{role}, #{sort})
            """)
    int insertPhoto(
            @Param("assessmentId") long assessmentId,
            @Param("fileId") String fileId,
            @Param("role") String role,
            @Param("sort") int sort
    );

    @Select("""
            SELECT assessment_id, file_id, role, sort
            FROM book_assessment_photos
            WHERE assessment_id = #{assessmentId}
            ORDER BY sort ASC
            """)
    List<BookPhoto> listPhotos(long assessmentId);

    @Insert("""
            INSERT INTO book_defects (assessment_id, file_id, defect_type, x, y, width, height)
            VALUES (#{assessmentId}, #{fileId}, #{defectType}, #{x}, #{y}, #{width}, #{height})
            """)
    int insertDefect(BookDefect defect);

    @Select("""
            SELECT id, assessment_id, file_id, defect_type, x, y, width, height
            FROM book_defects
            WHERE assessment_id = #{assessmentId}
            ORDER BY id ASC
            """)
    List<BookDefect> listDefects(long assessmentId);

    @Insert("""
            INSERT INTO book_listings (
                goods_id, assessment_id, book_kind, edition, isbn, grade, grade_source, disclaimer
            ) VALUES (
                #{goodsId}, #{assessmentId}, #{bookKind}, #{edition}, #{isbn}, #{grade}, #{gradeSource}, #{disclaimer}
            )
            """)
    int insertListing(BookListing listing);

    @Select("""
            SELECT goods_id, assessment_id, book_kind, edition, isbn, grade, grade_source, disclaimer
            FROM book_listings WHERE goods_id = #{goodsId}
            """)
    BookListing findListing(long goodsId);

    @Select("""
            SELECT goods_id, assessment_id, book_kind, edition, isbn, grade, grade_source, disclaimer
            FROM book_listings WHERE assessment_id = #{assessmentId}
            """)
    BookListing findListingByAssessment(long assessmentId);

    @Select("""
            <script>
            SELECT goods_id, assessment_id, book_kind, edition, isbn, grade, grade_source, disclaimer
            FROM book_listings
            WHERE goods_id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    List<BookListing> listListings(@Param("ids") Collection<Long> ids);

    @Select("""
            SELECT g.price
            FROM goods g
            INNER JOIN book_listings bl ON bl.goods_id = g.id
            WHERE bl.grade = #{grade}
              AND g.title = #{title}
              AND g.status IN ('ON_SALE', 'SOLD')
            """)
    List<Integer> samplePrices(@Param("title") String title, @Param("grade") String grade);

    @Select("SELECT id FROM categories WHERE icon = 'books' AND enabled = 1 ORDER BY id LIMIT 1")
    Long findBooksCategoryId();

    @Select("SELECT COUNT(*) FROM book_snapshots WHERE goods_id = #{goodsId}")
    int countSnapshots(long goodsId);

    @Insert("""
            INSERT INTO book_snapshots (
                order_id, goods_id, assessment_id, grade, grade_source, book_kind, edition, isbn,
                photos_json, defects_json
            ) VALUES (
                #{orderId}, #{goodsId}, #{assessmentId}, #{grade}, #{gradeSource}, #{bookKind}, #{edition}, #{isbn},
                #{photosJson}, #{defectsJson}
            )
            """)
    int insertSnapshot(BookSnapshotRow row);

    @Select("""
            SELECT order_id, goods_id, assessment_id, grade, grade_source, book_kind, edition, isbn,
                   photos_json, defects_json, frozen_at
            FROM book_snapshots WHERE order_id = #{orderId}
            """)
    BookSnapshotRow findSnapshot(long orderId);

    @Insert("""
            INSERT INTO book_disputes (order_id, opener_id, description, suggestion, basis)
            VALUES (#{orderId}, #{openerId}, #{description}, #{suggestion}, #{basis})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertDispute(BookDisputeRow row);

    @Select("""
            SELECT id, order_id, opener_id, description, suggestion, basis, created_at
            FROM book_disputes WHERE order_id = #{orderId}
            """)
    BookDisputeRow findDispute(long orderId);

    @Insert("""
            INSERT INTO book_dispute_files (dispute_id, file_id, sort)
            VALUES (#{disputeId}, #{fileId}, #{sort})
            """)
    int insertDisputeFile(
            @Param("disputeId") long disputeId,
            @Param("fileId") String fileId,
            @Param("sort") int sort
    );

    @Select("""
            SELECT file_id FROM book_dispute_files WHERE dispute_id = #{disputeId} ORDER BY sort ASC
            """)
    List<String> listDisputeFiles(long disputeId);

    @Select("""
            <script>
            SELECT """ + ASSESSMENT_COLUMNS + """
            FROM book_assessments
            <where>
              <if test="status != null">status = #{status}</if>
            </where>
            ORDER BY id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<BookAssessment> adminList(
            @Param("status") String status,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*) FROM book_assessments
            <where>
              <if test="status != null">status = #{status}</if>
            </where>
            </script>
            """)
    long adminCount(@Param("status") String status);

    @Update("""
            UPDATE book_assessments
            SET inspected_by = #{adminId},
                inspected_at = CURRENT_TIMESTAMP(3),
                inspect_note = #{note}
            WHERE id = #{id}
              AND status IN ('DONE', 'NEED_RETAKE', 'FAILED')
            """)
    int inspect(@Param("id") long id, @Param("adminId") long adminId, @Param("note") String note);
}
