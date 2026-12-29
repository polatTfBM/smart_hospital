package com.polat.smarthospital.dto;

import java.util.Map;

import org.springframework.data.domain.Pageable;

/** Kullanıcı listesinin adres parametreleri; ortak listeye ek olarak durum filtresi taşır, filter roldür. */
public record UserListQuery(String q, String filter, String status, String sort, String dir, Integer page) {

    public static final String ACTIVE = "active";
    public static final String INACTIVE = "inactive";

    public UserListQuery {
        ListQuery common = new ListQuery(q, filter, sort, dir, page);
        q = common.q();
        filter = common.filter();
        status = ACTIVE.equals(status) || INACTIVE.equals(status) ? status : "";
        sort = common.sort();
        dir = common.dir();
        page = common.page();
    }

    public Pageable toPageable(Map<String, String[]> sortExpressions) {
        return common().toPageable(sortExpressions);
    }

    /** Durum filtresinin veritabanı karşılığı; filtre yoksa null döner. */
    public Boolean active() {
        return status.isEmpty() ? null : ACTIVE.equals(status);
    }

    /** Sıralama ve sayfa bağlantılarının durum filtresini koruyan adresi. */
    public String path() {
        return status.isEmpty() ? "/admin/users" : "/admin/users?status=" + status;
    }

    public String nextDir(String column) {
        return common().nextDir(column);
    }

    public String ariaSort(String column) {
        return common().ariaSort(column);
    }

    public boolean filtered() {
        return common().filtered() || !status.isEmpty();
    }

    private ListQuery common() {
        return new ListQuery(q, filter, sort, dir, page);
    }
}
