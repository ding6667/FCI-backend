package com.fci.pur.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "t_supplier_certificate", schema = "fci_pur")
public class TSupplierCertificate extends AuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @NotNull
    @Size(max = 30)
    @NotNull
    @Column(name = "cert_type", nullable = false, length = 30)
    private String certType;

    @Size(max = 80)
    @NotNull
    @Column(name = "cert_no", nullable = false, length = 80)
    private String certNo;

    @Size(max = 100)
    @Column(name = "issue_org", length = 100)
    private String issueOrg;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @NotNull
    @Column(name = "valid_to", nullable = false)
    private LocalDate validTo;

    @Size(max = 255)
    @NotNull
    @Column(name = "file_url", nullable = false)
    private String fileUrl;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "verify_status", nullable = false)
    private Byte verifyStatus;

    @NotNull
    @ColumnDefault("30")
    @Column(name = "warn_days", nullable = false)
    private Integer warnDays;

    @Column(name = "last_check_date")
    private LocalDate lastCheckDate;

}