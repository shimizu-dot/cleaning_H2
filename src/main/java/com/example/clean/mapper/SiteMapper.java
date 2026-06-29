package com.example.clean.mapper;

import com.example.clean.domain.Site;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface SiteMapper {

    @Insert("INSERT INTO sites(contractor_id, name, sort_order) VALUES(#{contractorId}, #{name}, #{sortOrder})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Site site);

    @Update("UPDATE sites SET name = #{name} WHERE id = #{id} AND contractor_id = #{contractorId}")
    int updateName(@Param("id") long id, @Param("contractorId") long contractorId, @Param("name") String name);

    @Delete("DELETE FROM sites WHERE id = #{id} AND contractor_id = #{contractorId}")
    int deleteById(@Param("id") long id, @Param("contractorId") long contractorId);

    @Select("SELECT id, contractor_id, name, sort_order FROM sites WHERE contractor_id = #{contractorId} ORDER BY sort_order")
    List<Site> findByContractorId(long contractorId);

    @Select("SELECT id, contractor_id, name, sort_order FROM sites WHERE id = #{id} AND contractor_id = #{contractorId}")
    Site findByIdAndContractorId(@Param("id") long id, @Param("contractorId") long contractorId);
}
