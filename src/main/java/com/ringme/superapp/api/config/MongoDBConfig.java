package com.ringme.superapp.api.config;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoCredential;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.connection.ClusterType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Configuration
public class MongoDBConfig {
    @Value("${mongodb.superapp.uri}")
    private String superappUri;
    @Value("${mongodb.superapp.dbname}")
    private String dbname;
    @Value("${mongodb.superapp.user}")
    private String user;
    @Value("${mongodb.superapp.pass}")
    private String pass;

    @Primary
    @Bean(name = "mongoDB_Superapp")
    public MongoTemplate superappMongoTemplate(@Autowired MongoClient mongoClient) throws Exception {
        return new MongoTemplate(mongoClient, dbname);
    }

//    @Primary
//    @Bean
//    public MongoDatabaseFactory superappDatabaseFactory() throws Exception {
//        MongoProperties mongoProperties = new MongoProperties();
////        mongoProperties.setUri(superappUri);
////        mongoProperties.setUsername("superapp");
////        mongoProperties.setPassword("S@2024!@#".toCharArray());
//
////        System.out.println("DATA" + mongoProperties.getUri());
//        return new SimpleMongoClientDatabaseFactory(mongo(), mongoProperties.getUri()
//        );
//    }

    @Bean
    public MongoClient mongo() throws IOException {
        MongoCredential credential = MongoCredential.createCredential(user, dbname, pass.toCharArray());
        ConnectionString connectionString = new ConnectionString(superappUri);

        MongoClientSettings settings = MongoClientSettings.builder()
                .credential(credential)
                .applyToClusterSettings(builder -> builder.requiredClusterType(ClusterType.REPLICA_SET)
                        .requiredReplicaSetName("Vtb-MongoDB-ReplSet")
                        .applyConnectionString(connectionString))
                .applyToSocketSettings(builder -> builder
                        .readTimeout(30, TimeUnit.SECONDS)  // Tăng thời gian đọc
                        .connectTimeout(30, TimeUnit.SECONDS))  // Tăng thời gian kết nối
                .applyToConnectionPoolSettings(builder -> builder
                        .maintenanceFrequency(1, TimeUnit.MINUTES)  // Giảm tần suất bảo trì
                        .maxConnectionIdleTime(10, TimeUnit.MINUTES))  // Đặt thời gian idle tối đa cho kết nối
                .build();
        return MongoClients.create(settings);
    }

}
