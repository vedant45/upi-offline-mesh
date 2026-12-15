package com.demo.upimesh.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "accounts")
public class Account {
    @Id
    private String vpa;
    private String holderName;
    @Column(precision = 15, scale = 2)
    private BigDecimal balance;
    @Version
    private Long version;

    public Account() {}
    public Account(String vpa, String holderName, BigDecimal balance) {
        this.vpa = vpa; this.holderName = holderName; this.balance = balance;
    }
    public String getVpa() { return vpa; }
    public void setVpa(String vpa) { this.vpa = vpa; }
    public String getHolderName() { return holderName; }
    public void setHolderName(String h) { this.holderName = h; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public Long getVersion() { return version; }
}