package com.ringme.superapp.api.dao.solr;

import com.ringme.superapp.api.dao.solr.entity.Game_Html5;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.solr.repository.Query;
import org.springframework.data.solr.repository.SolrCrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GameRepository extends SolrCrudRepository<Game_Html5, Integer> {

    Game_Html5 findByName(String name);
    List<Game_Html5> findByNameContaining(String name);
    @Query("name:*?0*")
    Page<Game_Html5> getGameLike(String name, Pageable pageable);

}
