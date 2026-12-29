package com.polat.smarthospital.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;

import com.polat.smarthospital.dto.TriageAssessment;
import com.polat.smarthospital.dto.TriageForm;
import com.polat.smarthospital.enums.TriageUrgency;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import tools.jackson.databind.json.JsonMapper;

/** Şikâyet kurallarını gerçek kural dosyasıyla dener. */
class SymptomAnalyzerTests {

    private static SymptomAnalyzer analyzer;

    @BeforeAll
    static void loadRules() throws IOException {
        try (InputStream input = SymptomAnalyzerTests.class.getResourceAsStream("/triage/rules.json")) {
            analyzer = new SymptomAnalyzer(JsonMapper.builder().build().readValue(input, TriageRules.class));
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Burnum akıyor, hapşırıyorum                       | Aile Hekimliği
            İki gündür grip oldum, halsizim                   | Aile Hekimliği
            Boğazım ağrıyor ve yutkunmakta zorlanıyorum       | Kulak Burun Boğaz
            BOĞAZIM ÇOK AĞRIYOR                               | Kulak Burun Boğaz
            Kulağım tıkandı                                   | Kulak Burun Boğaz
            Başım ağrıyor, ışıktan rahatsız oluyorum          | Nöroloji
            Gözlerim kızardı ve çapaklanıyor                  | Göz Hastalıkları
            Uzağı göremiyorum                                 | Göz Hastalıkları
            Yüzümde sivilceler çıktı                          | Dermatoloji
            Kollarımda kaşıntı ve döküntü var                 | Dermatoloji
            Kolumda kasıntı var                               | Dermatoloji
            Ayak bileğimi burktum, şişti                      | Ortopedi ve Travmatoloji
            Dizim ağrıyor                                     | Ortopedi ve Travmatoloji
            Belim tutuldu                                     | Fizik Tedavi ve Rehabilitasyon
            İdrar yaparken yanma oluyor                       | Üroloji
            Adetim gecikti                                    | Kadın Hastalıkları ve Doğum
            Uyuyamıyorum, sürekli kaygılıyım                  | Psikiyatri
            Göğsümde yanma var, ağzıma ekşi su geliyor        | Gastroenteroloji
            Midem ağrıyor                                     | Gastroenteroloji
            İshal oldum, midem bulanıyor                      | Enfeksiyon Hastalıkları
            Birkaç gündür balgamlı öksürüyorum                | Göğüs Hastalıkları
            Tansiyonum yüksek çıkıyor                         | Kardiyoloji
            Dişim ağrıyor                                     | Ağız ve Diş Sağlığı
            Dişim çok zonkluyor                               | Ağız ve Diş Sağlığı
            """)
    void simpleComplaintIsRoutedAutomatically(String complaint, String department) {
        TriageAssessment result = analyze(complaint, 2, "Hafif", 35);
        assertThat(result.automatic()).as(result.toString()).isTrue();
        assertThat(result.department()).isEqualTo(department);
        assertThat(result.condition()).isNotBlank();
        assertThat(result.symptoms()).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Göğsümde baskı var, sol koluma vuruyor", "Göğüs ağrım var", "Nefes alamıyorum",
            "nefes darlığı çekiyorum", "Ağzım kaydı, konuşamıyorum", "Kolumu oynatamıyorum", "Az önce bayıldım",
            "Kan kustum", "Kanama durmuyor", "İntihar etmeyi düşünüyorum", "Yaşamak istemiyorum",
            "Çok fazla ilaç içtim", "Yüzüm ve dudaklarım şişti", "Trafik kazası geçirdim", "Birden göremez oldum",
            "Burnum akıyor ama nefes almakta zorlanıyorum, nefesim yetmiyor",
            "Boğazım şişti nefes almak zor", "Soluk alamıyorum", "Yüzümün yarısı uyuştu",
            "Sol kolumda ağrı ve terleme var", "Hafif bir şikâyet. Başka sorunum yok ama göğsüm sıkışıyor"})
    void emergencySignIsNeverRoutedAutomatically(String complaint) {
        assertThat(analyze(complaint, 0, "Hafif", 35).urgency()).isEqualTo(TriageUrgency.EMERGENCY);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Mememde sertlik var                  | Genel Cerrahi
            İdrarımda kan gördüm                 | Üroloji
            Dışkımda kan var                     | Gastroenteroloji
            Kalbim hızlı çarpıyor                | Kardiyoloji
            Ateşim 39 derece, düşmüyor           | Enfeksiyon Hastalıkları
            Hamileyim, başım ağrıyor             | Kadın Hastalıkları ve Doğum
            Midem ağrıyor, ağzımdan kan geldi    | İç Hastalıkları
            Karnımın sağ alt tarafı ağrıyor      | Genel Cerrahi
            Elimde uyuşma var                    | Nöroloji
            Sebepsiz kilo kaybediyorum           | İç Hastalıkları
            """)
    void seriousSignGoesToReceptionWithDepartmentHint(String complaint, String department) {
        TriageAssessment result = analyze(complaint, 3, "Hafif", 35);
        assertThat(result.urgency()).isEqualTo(TriageUrgency.SERIOUS);
        assertThat(result.department()).isEqualTo(department);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Kendimi garip hissediyorum", "asdf qwer zxcv", "Başım ağrıyor ve dişim ağrıyor",
            "Belim ağrıyor, idrarda yanma var, sık idrara çıkıyorum", "Karnım ağrıyor, kusuyorum, ateşim var",
            "Göğüs ağrım yok", "Başım ağrımıyor"})
    void unclearComplaintGoesToReception(String complaint) {
        assertThat(analyze(complaint, 3, "Hafif", 35).urgency()).isEqualTo(TriageUrgency.UNCERTAIN);
    }

    @Test
    void severityAgeAndDurationStopAutomaticRouting() {
        String cold = "Burnum akıyor, hapşırıyorum";
        assertThat(analyze(cold, 2, "Şiddetli", 35).urgency()).isEqualTo(TriageUrgency.SERIOUS);
        assertThat(analyze(cold, 60, "Hafif", 35).urgency()).isEqualTo(TriageUrgency.SERIOUS);
        assertThat(analyze(cold, 2, "Hafif", 0).urgency()).isEqualTo(TriageUrgency.SERIOUS);
    }

    @Test
    void childrenAreRoutedToPediatricsExceptForTeeth() {
        assertThat(analyze("Burnu akıyor, hapşırıyor", 2, "Hafif", 6).department())
                .isEqualTo("Çocuk Sağlığı ve Hastalıkları");
        assertThat(analyze("Dişi ağrıyor", 2, "Hafif", 6).department()).isEqualTo("Ağız ve Diş Sağlığı");
    }

    private static TriageAssessment analyze(String complaint, int days, String severity, int age) {
        TriageForm form = new TriageForm();
        form.setComplaint(complaint);
        form.setDurationDays(days);
        form.setSeverity(severity);
        return analyzer.analyze(form, age);
    }
}
