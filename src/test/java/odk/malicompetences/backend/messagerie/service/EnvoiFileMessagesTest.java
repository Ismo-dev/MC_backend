package odk.malicompetences.backend.messagerie.service;

import odk.malicompetences.backend.messagerie.entity.MessageSortant;
import odk.malicompetences.backend.messagerie.entity.StatutMessage;
import odk.malicompetences.backend.messagerie.entity.TypeDestinataire;
import odk.malicompetences.backend.messagerie.repository.MessageSortantRepository;
import odk.malicompetences.backend.messagerie.service.MessagerieProperties.PasserelleHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** File d'attente asynchrone anti-ban (cahier des charges v2.0, §4.1). */
class EnvoiFileMessagesTest {

    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 11, 24, 9, 0);

    /** Canal simulé : enregistre les envois, peut échouer à la demande. */
    static class CanalSimule implements CanalMessagerie {
        final String nom;
        boolean enPanne;
        final List<String> recus = new ArrayList<>();
        CanalSimule(String nom) { this.nom = nom; }
        public String nom() { return nom; }
        public void envoyer(String destinataire, String message) {
            if (enPanne) throw new EchecEnvoiException(nom + " en panne");
            recus.add(destinataire + "|" + message);
        }
    }

    private MessageSortantRepository file;
    private CanalSimule whatsapp;
    private CanalSimule sms;
    private EnvoiFileMessages envoi;

    private static MessagerieProperties config(int debit) {
        PasserelleHttp vide = new PasserelleHttp("", "Authorization", "", "{}", 1000);
        return new MessagerieProperties("whatsapp", "sms", "aucun", debit, 0, 10, 3, vide, vide, vide);
    }

    @BeforeEach
    void setUp() {
        file = mock(MessageSortantRepository.class);
        whatsapp = new CanalSimule("whatsapp");
        sms = new CanalSimule("sms");
        envoi = construire(20);
        when(file.findByStatutAndExpireLeBefore(any(), any())).thenReturn(List.of());
    }

    private EnvoiFileMessages construire(int debit) {
        return new EnvoiFileMessages(file, new CanauxMessagerie(whatsapp, sms, null), config(debit),
                new TransactionTemplate(mock(PlatformTransactionManager.class)),
                Clock.fixed(MAINTENANT.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private MessageSortant message(String texte) {
        MessageSortant m = new MessageSortant();
        m.setTypeDestinataire(TypeDestinataire.TELEPHONE);
        m.setDestinataire("+22370000000");
        m.setContenu(texte);
        m.setObjet("CODE_OTP");
        m.setCreeLe(MAINTENANT);
        m.setProchaineTentativeLe(MAINTENANT);
        return m;
    }

    private void enFile(MessageSortant... messages) {
        when(file.findByStatutAndProchaineTentativeLeLessThanEqualOrderByCreeLeAsc(eq(StatutMessage.EN_ATTENTE), any(), any(Pageable.class)))
                .thenReturn(List.of(messages));
    }

    @Test
    void unMessageEstEnvoyeParWhatsAppPuisSonTexteEstEfface() {
        MessageSortant m = message("Code 123456");
        enFile(m);

        assertEquals(1, envoi.traiter());

        assertEquals(List.of("+22370000000|Code 123456"), whatsapp.recus);
        assertEquals(StatutMessage.ENVOYE, m.getStatut());
        assertEquals("whatsapp", m.getCanalUtilise());
        assertNull(m.getContenu(), "le code ne doit pas rester en base après l'envoi");
        assertEquals(MAINTENANT, m.getEnvoyeLe());
    }

    @Test
    void siWhatsAppEchoueLeMessageBasculeSurLeSms() {
        whatsapp.enPanne = true;
        MessageSortant m = message("Code 654321");
        enFile(m);

        envoi.traiter();

        assertEquals(StatutMessage.ENVOYE, m.getStatut());
        assertEquals("sms", m.getCanalUtilise());
        assertEquals(1, sms.recus.size());
    }

    @Test
    void siToutEchoueLeMessageEstRetenteDePlusEnPlusTard() {
        whatsapp.enPanne = true;
        sms.enPanne = true;
        MessageSortant m = message("Code");
        enFile(m);

        envoi.traiter();
        assertEquals(StatutMessage.EN_ATTENTE, m.getStatut());
        assertEquals(1, m.getTentatives());
        assertEquals(MAINTENANT.plusSeconds(30), m.getProchaineTentativeLe());
        assertNotNull(m.getContenu());

        envoi.traiter();
        assertEquals(MAINTENANT.plusSeconds(60), m.getProchaineTentativeLe());

        envoi.traiter();   // 3e échec = maxTentatives
        assertEquals(StatutMessage.ECHEC, m.getStatut());
        assertNull(m.getContenu());
        assertTrue(m.getDerniereErreur().contains("whatsapp en panne"));
    }

    @Test
    void unMessagePerimeNEstJamaisEnvoye() {
        MessageSortant perime = message("Code expiré");
        perime.setExpireLe(MAINTENANT.minusMinutes(1));
        when(file.findByStatutAndExpireLeBefore(StatutMessage.EN_ATTENTE, MAINTENANT)).thenReturn(List.of(perime));
        enFile();

        envoi.traiter();

        assertEquals(StatutMessage.EXPIRE, perime.getStatut());
        assertNull(perime.getContenu());
        assertTrue(whatsapp.recus.isEmpty());
    }

    @Test
    void leDebitMaximalParMinuteEstRespecte() {
        when(file.countByStatutAndEnvoyeLeAfter(eq(StatutMessage.ENVOYE), any())).thenReturn(20L);
        enFile(message("a"));

        assertEquals(0, envoi.traiter());

        assertTrue(whatsapp.recus.isEmpty());
        verify(file, never()).findByStatutAndProchaineTentativeLeLessThanEqualOrderByCreeLeAsc(any(), any(), any());
    }

    @Test
    void leLotEstLimiteAuDebitRestant() {
        when(file.countByStatutAndEnvoyeLeAfter(eq(StatutMessage.ENVOYE), any())).thenReturn(17L);
        enFile();

        envoi.traiter();

        verify(file).findByStatutAndProchaineTentativeLeLessThanEqualOrderByCreeLeAsc(
                eq(StatutMessage.EN_ATTENTE), eq(MAINTENANT), argThat((Pageable p) -> p.getPageSize() == 3));
    }

    @Test
    void laConfigurationChoisitLesCanaux() {
        PasserelleHttp vide = new PasserelleHttp("", "Authorization", "", "{}", 1000);
        PasserelleHttp whatsappOk = new PasserelleHttp("http://127.0.0.1:9/wa", "Authorization", "", "{}", 1000);
        CanauxMessagerie canaux = new CanauxMessagerie(new MessagerieProperties(
                "whatsapp", "", "aucun", 20, 0, 10, 5, whatsappOk, vide, vide));
        assertEquals("whatsapp", canaux.principal(TypeDestinataire.TELEPHONE).orElseThrow().nom());
        assertTrue(canaux.secours(TypeDestinataire.TELEPHONE).isEmpty());
        assertFalse(canaux.actif(TypeDestinataire.EMAIL));

        assertThrows(IllegalStateException.class, () -> new CanauxMessagerie(new MessagerieProperties(
                "pigeon", "", "log", 20, 0, 10, 5, vide, vide, vide)));
        assertThrows(IllegalStateException.class, () -> new CanauxMessagerie(new MessagerieProperties(
                "sms", "", "log", 20, 0, 10, 5, vide, vide, vide)), "sms sans URL");
    }
}
