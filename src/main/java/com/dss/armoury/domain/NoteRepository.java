package com.dss.armoury.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface NoteRepository extends JpaRepository<Note, String> {

    List<Note> findByItemKeyIn(Collection<String> keys);

    @Query("""
        select n from Note n
        where (:owner is null or lower(n.owner) like lower(concat('%', :owner, '%')))
          and (:category is null or n.category = :category)
        order by n.owner asc, n.itemKey asc
        """)
    List<Note> search(@Param("owner") String owner, @Param("category") String category);
}
