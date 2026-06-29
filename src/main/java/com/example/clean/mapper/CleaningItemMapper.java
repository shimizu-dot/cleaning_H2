package com.example.clean.mapper;

import com.example.clean.domain.CleaningItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CleaningItemMapper {

    @Insert("""
        INSERT INTO cleaning_items(site_id, name, cycle, comment, assignee_member_id, assignment_method, sort_order)
        VALUES(#{siteId}, #{name}, #{cycle}, #{comment}, #{assigneeMemberId}, #{assignmentMethod}, #{sortOrder})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(CleaningItem item);

    @Select("""
        SELECT id, site_id, name, cycle, comment, assignee_member_id, assignment_method, sort_order
        FROM cleaning_items
        WHERE id = #{id} AND site_id = #{siteId}
        """)
    CleaningItem findByIdAndSiteId(@Param("id") long id, @Param("siteId") long siteId);

    @Select("""
        SELECT id, site_id, name, cycle, comment, assignee_member_id, assignment_method, sort_order
        FROM cleaning_items
        WHERE site_id = #{siteId}
        ORDER BY sort_order, id
        """)
    List<CleaningItem> findBySiteId(@Param("siteId") long siteId);

    @Update("""
        UPDATE cleaning_items
        SET name = #{name}, cycle = #{cycle}, comment = #{comment}, assignee_member_id = #{assigneeMemberId}, assignment_method = #{assignmentMethod}
        WHERE id = #{id} AND site_id = #{siteId}
        """)
    int update(
            @Param("id") long id,
            @Param("siteId") long siteId,
            @Param("name") String name,
            @Param("cycle") String cycle,
            @Param("comment") String comment,
            @Param("assigneeMemberId") Long assigneeMemberId,
            @Param("assignmentMethod") String assignmentMethod);

    @Update("""
        UPDATE cleaning_items
        SET assignee_member_id = #{assigneeMemberId}, assignment_method = #{assignmentMethod}
        WHERE id = #{id} AND site_id = #{siteId}
        """)
    int updateAssignment(
            @Param("id") long id,
            @Param("siteId") long siteId,
            @Param("assigneeMemberId") Long assigneeMemberId,
            @Param("assignmentMethod") String assignmentMethod);

    @Delete("DELETE FROM cleaning_items WHERE id = #{id} AND site_id = #{siteId}")
    int deleteById(@Param("id") long id, @Param("siteId") long siteId);
}
