package com.example.clean.mapper;

import com.example.clean.domain.Contractor;
import org.apache.ibatis.annotations.*;

@Mapper
public interface ContractorMapper {

    @Insert("INSERT INTO contractors(name, username, password_hash) VALUES(#{name}, #{username}, #{passwordHash})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Contractor contractor);

    @Select("SELECT id, name, username, password_hash, theme_mode, language_code FROM contractors WHERE id = #{id}")
    Contractor findById(long id);

    @Select("SELECT id, name, username, password_hash, theme_mode, language_code FROM contractors WHERE username = #{username}")
    Contractor findByUsername(String username);

    @Update("""
        UPDATE contractors
        SET theme_mode = #{themeMode}
        WHERE id = #{id}
        """)
    int updateThemeMode(@Param("id") long id, @Param("themeMode") String themeMode);

    @Update("""
        UPDATE contractors
        SET language_code = #{languageCode}
        WHERE id = #{id}
        """)
    int updateLanguageCode(@Param("id") long id, @Param("languageCode") String languageCode);
}
