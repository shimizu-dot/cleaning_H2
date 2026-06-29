package com.example.clean.mapper;

import com.example.clean.domain.CleaningPlan;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CleaningPlanMapper {

    @Insert("""
        INSERT INTO cleaning_plans(site_id, period_type, start_date)
        VALUES(#{siteId}, #{periodType}, #{startDate})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(CleaningPlan plan);

    @Select("""
        SELECT id, site_id, period_type, start_date
        FROM cleaning_plans
        WHERE id = #{id} AND site_id = #{siteId}
        """)
    CleaningPlan findByIdAndSiteId(@Param("id") long id, @Param("siteId") long siteId);

    @Select("""
        SELECT id, site_id, period_type, start_date
        FROM cleaning_plans
        WHERE site_id = #{siteId}
        ORDER BY start_date DESC, id DESC
        """)
    List<CleaningPlan> findBySiteId(@Param("siteId") long siteId);

    @Update("""
        UPDATE cleaning_plans
        SET period_type = #{periodType}, start_date = #{startDate}
        WHERE id = #{id} AND site_id = #{siteId}
        """)
    int update(
            @Param("id") long id,
            @Param("siteId") long siteId,
            @Param("periodType") String periodType,
            @Param("startDate") java.time.LocalDate startDate);

    @Delete("DELETE FROM cleaning_plans WHERE id = #{id} AND site_id = #{siteId}")
    int deleteById(@Param("id") long id, @Param("siteId") long siteId);
}
