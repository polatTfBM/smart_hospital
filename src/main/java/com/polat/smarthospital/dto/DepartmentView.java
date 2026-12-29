package com.polat.smarthospital.dto;

/** Liste ve detay ekranında gösterilen bölüm bilgisi ve bağlı doktor sayısı. */
public record DepartmentView(Long id, String name, String description, long doctorCount) {
}
