package com.polat.smarthospital.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Stream;

import jakarta.persistence.Table;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ResolvableType;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Bütün repository'leri gerçek PostgreSQL veritabanına karşı okur.
 * Oturum salt okunur açıldığı için bu testler veriyi değiştiremez.
 */
@SpringBootTest(properties =
        "spring.datasource.hikari.connection-init-sql=SET SESSION CHARACTERISTICS AS TRANSACTION READ ONLY")
class RepositoryReadOnlyTests {

    private static final int EXPECTED_TABLE_COUNT = 21;

    @Autowired
    private List<JpaRepository<?, ?>> repositories;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void sessionIsReadOnly() {
        assertThat(jdbcTemplate.queryForObject("SHOW transaction_read_only", String.class)).isEqualTo("on");
    }

    @Test
    void everyTableHasExactlyOneRepository() {
        List<String> databaseTables = jdbcTemplate.queryForList(
                "SELECT tablename FROM pg_tables WHERE schemaname = 'public'", String.class);

        assertThat(databaseTables).hasSize(EXPECTED_TABLE_COUNT);
        assertThat(repositories.stream().map(this::tableName)).containsExactlyInAnyOrderElementsOf(databaseTables);
    }

    @TestFactory
    Stream<DynamicTest> repositoryReadsItsTable() {
        return repositories.stream().map(repository -> {
            String table = tableName(repository);
            return DynamicTest.dynamicTest(table, () -> {
                Long expected = jdbcTemplate.queryForObject("SELECT count(*) FROM public." + table, Long.class);

                assertThat(repository.count()).isEqualTo(expected);
                assertThat(repository.findAll(PageRequest.of(0, 5)).getTotalElements()).isEqualTo(expected);
            });
        });
    }

    /** Repository'nin yönettiği Entity üzerindeki tablo adını bulur. */
    private String tableName(JpaRepository<?, ?> repository) {
        Class<?> repositoryInterface = Stream.of(repository.getClass().getInterfaces())
                .filter(JpaRepository.class::isAssignableFrom)
                .findFirst()
                .orElseThrow();
        Class<?> entityType = ResolvableType.forClass(repositoryInterface)
                .as(JpaRepository.class)
                .getGeneric(0)
                .resolve();
        return entityType.getAnnotation(Table.class).name();
    }
}
