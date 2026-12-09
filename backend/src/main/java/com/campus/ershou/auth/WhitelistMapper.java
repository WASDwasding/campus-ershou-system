package com.campus.ershou.auth;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface WhitelistMapper {

    @Select("SELECT COUNT(*) FROM campus_whitelist")
    long count();

    @Select("""
            SELECT id, student_no_hash, student_no_masked, name, college, status, imported_by, updated_at
            FROM campus_whitelist
            WHERE student_no_hash = #{hash}
            """)
    WhitelistRow findByHash(String hash);

    @Insert("""
            INSERT INTO campus_whitelist (student_no_hash, student_no_masked, name, college, status, imported_by)
            VALUES (#{studentNoHash}, #{studentNoMasked}, #{name}, #{college}, #{status}, #{importedBy})
            ON DUPLICATE KEY UPDATE
                student_no_masked = VALUES(student_no_masked),
                name = VALUES(name),
                college = VALUES(college),
                status = VALUES(status),
                imported_by = VALUES(imported_by),
                updated_at = CURRENT_TIMESTAMP(3)
            """)
    int upsert(WhitelistRow row);

    @Select("""
            <script>
            SELECT id, student_no_hash, student_no_masked, name, college, status, imported_by, updated_at
            FROM campus_whitelist
            <where>
                <if test="status != null">status = #{status}</if>
                <if test="hash != null">AND student_no_hash = #{hash}</if>
                <if test="keyword != null">
                    AND (name LIKE #{keyword} ESCAPE '\\\\'
                      OR college LIKE #{keyword} ESCAPE '\\\\')
                </if>
            </where>
            ORDER BY id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<WhitelistRow> list(
            @Param("status") String status,
            @Param("hash") String hash,
            @Param("keyword") String keyword,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM campus_whitelist
            <where>
                <if test="status != null">status = #{status}</if>
                <if test="hash != null">AND student_no_hash = #{hash}</if>
                <if test="keyword != null">
                    AND (name LIKE #{keyword} ESCAPE '\\\\'
                      OR college LIKE #{keyword} ESCAPE '\\\\')
                </if>
            </where>
            </script>
            """)
    long countFiltered(@Param("status") String status, @Param("hash") String hash, @Param("keyword") String keyword);
}
