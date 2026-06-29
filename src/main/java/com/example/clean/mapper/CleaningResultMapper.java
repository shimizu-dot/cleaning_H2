package com.example.clean.mapper;

import com.example.clean.domain.CleaningResult;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CleaningResultMapper {

    @Insert("""
        INSERT INTO cleaning_results(site_id, cleaning_item_id, item_name, assignee_name, executed_date, note)
        VALUES(#{siteId}, #{cleaningItemId}, #{itemName}, #{assigneeName}, #{executedDate}, #{note})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(CleaningResult result);

    @Select("""
        SELECT id, site_id, cleaning_item_id, item_name, assignee_name, executed_date, note, created_at
        FROM cleaning_results
        WHERE site_id = #{siteId}
        ORDER BY executed_date DESC, created_at DESC
        LIMIT 100
        """)
    List<CleaningResult> findBySiteId(@Param("siteId") long siteId);
}
