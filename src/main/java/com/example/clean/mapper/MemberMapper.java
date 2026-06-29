package com.example.clean.mapper;

import com.example.clean.domain.Member;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface MemberMapper {

    @Insert("INSERT INTO site_members(site_id, name, sort_order) VALUES(#{siteId}, #{name}, #{sortOrder})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Member member);

    @Select("SELECT id, site_id, name, sort_order FROM site_members WHERE id = #{id} AND site_id = #{siteId}")
    Member findByIdAndSiteId(@Param("id") long id, @Param("siteId") long siteId);

    @Select("SELECT id, site_id, name, sort_order FROM site_members WHERE site_id = #{siteId} ORDER BY sort_order, id")
    List<Member> findBySiteId(@Param("siteId") long siteId);

    @Update("UPDATE site_members SET name = #{name} WHERE id = #{id} AND site_id = #{siteId}")
    int updateName(@Param("id") long id, @Param("siteId") long siteId, @Param("name") String name);

    @Delete("DELETE FROM site_members WHERE id = #{id} AND site_id = #{siteId}")
    int deleteById(@Param("id") long id, @Param("siteId") long siteId);
}
