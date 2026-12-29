package com.polat.smarthospital.dto;

import java.time.LocalDate;
import java.util.Objects;
import java.util.stream.Stream;

import lombok.Getter;
import lombok.Setter;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

/** Randevu listesinin arama, filtre, sıralama ve sayfa parametreleri; geçersiz değerler yok sayılır. */
@Getter
@Setter
public class AppointmentQuery {

    private String q = "";
    private Long departmentId;
    private Long doctorId;
    private Long priorityId;
    private Long statusId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    /** "asc" en eski, diğer bütün değerler en yeni randevuyu üste getirir. */
    private String dir = "desc";
    private int page;

    public boolean ascending() {
        return "asc".equals(dir);
    }

    public boolean filtered() {
        return StringUtils.hasText(q)
                || Stream.of(departmentId, doctorId, priorityId, statusId, date).anyMatch(Objects::nonNull);
    }

    /** Filtreleri koruyarak başka bir sayfanın adresini üretir. */
    public String pageUrl(String path, int targetPage) {
        return url(path, dir, targetPage);
    }

    /** Filtreleri koruyarak tarih sıralamasını tersine çevirir. */
    public String reverseUrl(String path) {
        return url(path, ascending() ? "desc" : "asc", 0);
    }

    private String url(String path, String direction, int targetPage) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(path);
        if (StringUtils.hasText(q)) {
            builder.queryParam("q", "{q}");
        }
        add(builder, "departmentId", departmentId);
        add(builder, "doctorId", doctorId);
        add(builder, "priorityId", priorityId);
        add(builder, "statusId", statusId);
        add(builder, "date", date);
        builder.queryParam("dir", direction).queryParam("page", targetPage);
        return StringUtils.hasText(q)
                ? builder.encode().buildAndExpand(q).toUriString()
                : builder.build().toUriString();
    }

    private static void add(UriComponentsBuilder builder, String name, Object value) {
        if (value != null) {
            builder.queryParam(name, value);
        }
    }
}
