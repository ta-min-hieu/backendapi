package com.ringme.superapp.api.dao.solr.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import org.apache.solr.client.solrj.beans.Field;
import org.springframework.data.annotation.Id;
import org.springframework.data.solr.core.mapping.SolrDocument;

@NoArgsConstructor
@AllArgsConstructor
@Getter@Setter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@SolrDocument(collection = "game_html5")
public class Game_Html5 {
    @Id
    @Field
    private Integer id;
    @Field
    private String name;
    @Field
    private String icon;
    @Field
    private String font;
    @Field
    private String link;

}
