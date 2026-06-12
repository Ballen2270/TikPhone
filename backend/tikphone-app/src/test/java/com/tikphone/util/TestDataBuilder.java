package com.tikphone.util;

import com.tikphone.crm.entity.Customer;
import com.tikphone.crm.entity.CustomerNeed;
import com.tikphone.crm.entity.FollowUpRecord;
import com.tikphone.inventory.entity.PhoneStock;
import com.tikphone.sales.entity.InstallmentContract;
import com.tikphone.sales.entity.InstallmentPayment;
import com.tikphone.sales.entity.SalesOrder;
import com.tikphone.system.entity.SysRole;
import com.tikphone.system.entity.SysUser;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Fluent builders for test data with sensible defaults.
 * Placed in tikphone-app test module since it references entities from all business modules.
 */
public class TestDataBuilder {

    public static SysUserBuilder user() { return new SysUserBuilder(); }
    public static CustomerBuilder customer() { return new CustomerBuilder(); }
    public static CustomerNeedBuilder customerNeed() { return new CustomerNeedBuilder(); }
    public static FollowUpRecordBuilder followUpRecord() { return new FollowUpRecordBuilder(); }
    public static SalesOrderBuilder salesOrder() { return new SalesOrderBuilder(); }
    public static InstallmentContractBuilder installmentContract() { return new InstallmentContractBuilder(); }
    public static PhoneStockBuilder phoneStock() { return new PhoneStockBuilder(); }
    public static SysRoleBuilder role() { return new SysRoleBuilder(); }

    public static class SysUserBuilder {
        private Long id;
        private String username = "testuser";
        private String password = "$2a$10$encodedpassword";
        private String realName = "Test User";
        private String phone = "+2341234567890";
        private String email = "test@tikphone.com";
        private Long orgId = 1L;
        private Integer status = 1;

        public SysUserBuilder id(Long id) { this.id = id; return this; }
        public SysUserBuilder username(String v) { this.username = v; return this; }
        public SysUserBuilder password(String v) { this.password = v; return this; }
        public SysUserBuilder realName(String v) { this.realName = v; return this; }
        public SysUserBuilder phone(String v) { this.phone = v; return this; }
        public SysUserBuilder orgId(Long v) { this.orgId = v; return this; }
        public SysUserBuilder status(Integer v) { this.status = v; return this; }

        public SysUser build() {
            SysUser u = new SysUser();
            u.setId(id); u.setUsername(username); u.setPassword(password);
            u.setRealName(realName); u.setPhone(phone); u.setEmail(email);
            u.setOrgId(orgId); u.setStatus(status);
            return u;
        }
    }

    public static class CustomerBuilder {
        private Long id;
        private String customerNo = "CUS-20260611-001";
        private String customerName = "John Doe";
        private String phone = "+2349876543210";
        private Integer customerStatus = 1;
        private String customerLevel = "C";
        private Long assignedUserId;
        private Long orgId = 1L;
        private Integer isInPool = 0;
        private Integer isDeleted = 0;
        private String sourcePlatform = "TIKTOK";
        private LocalDateTime lastContactTime = LocalDateTime.now();
        private LocalDateTime nextFollowUpTime;
        private Integer reminderLevel = 0;
        private Integer reclaimCount = 0;
        private CustomerNeed need;

        public CustomerBuilder id(Long v) { this.id = v; return this; }
        public CustomerBuilder customerNo(String v) { this.customerNo = v; return this; }
        public CustomerBuilder customerName(String v) { this.customerName = v; return this; }
        public CustomerBuilder phone(String v) { this.phone = v; return this; }
        public CustomerBuilder customerStatus(Integer v) { this.customerStatus = v; return this; }
        public CustomerBuilder customerLevel(String v) { this.customerLevel = v; return this; }
        public CustomerBuilder assignedUserId(Long v) { this.assignedUserId = v; return this; }
        public CustomerBuilder orgId(Long v) { this.orgId = v; return this; }
        public CustomerBuilder isInPool(Integer v) { this.isInPool = v; return this; }
        public CustomerBuilder isDeleted(Integer v) { this.isDeleted = v; return this; }
        public CustomerBuilder sourcePlatform(String v) { this.sourcePlatform = v; return this; }
        public CustomerBuilder lastContactTime(LocalDateTime v) { this.lastContactTime = v; return this; }
        public CustomerBuilder nextFollowUpTime(LocalDateTime v) { this.nextFollowUpTime = v; return this; }
        public CustomerBuilder reminderLevel(Integer v) { this.reminderLevel = v; return this; }
        public CustomerBuilder reclaimCount(Integer v) { this.reclaimCount = v; return this; }
        public CustomerBuilder need(CustomerNeed v) { this.need = v; return this; }

        public Customer build() {
            Customer c = new Customer();
            c.setId(id); c.setCustomerNo(customerNo); c.setCustomerName(customerName);
            c.setPhone(phone); c.setCustomerStatus(customerStatus); c.setCustomerLevel(customerLevel);
            c.setAssignedUserId(assignedUserId); c.setOrgId(orgId); c.setIsInPool(isInPool);
            c.setIsDeleted(isDeleted); c.setSourcePlatform(sourcePlatform);
            c.setLastContactTime(lastContactTime); c.setNextFollowUpTime(nextFollowUpTime);
            c.setReminderLevel(reminderLevel); c.setReclaimCount(reclaimCount); c.setNeed(need);
            return c;
        }
    }

    public static class CustomerNeedBuilder {
        private Long id;
        private Long customerId = 1L;
        private String intendedModel = "iPhone 15";
        private String intendedBrand = "Apple";
        private BigDecimal budgetMin = new BigDecimal("100000");
        private BigDecimal budgetMax = new BigDecimal("200000");
        private Integer paymentType = 1;

        public CustomerNeedBuilder id(Long v) { this.id = v; return this; }
        public CustomerNeedBuilder customerId(Long v) { this.customerId = v; return this; }
        public CustomerNeedBuilder intendedModel(String v) { this.intendedModel = v; return this; }
        public CustomerNeedBuilder intendedBrand(String v) { this.intendedBrand = v; return this; }
        public CustomerNeedBuilder paymentType(Integer v) { this.paymentType = v; return this; }

        public CustomerNeed build() {
            CustomerNeed n = new CustomerNeed();
            n.setId(id); n.setCustomerId(customerId); n.setIntendedModel(intendedModel);
            n.setIntendedBrand(intendedBrand); n.setBudgetMin(budgetMin); n.setBudgetMax(budgetMax);
            n.setPaymentType(paymentType);
            return n;
        }
    }

    public static class FollowUpRecordBuilder {
        private Long id;
        private Long customerId = 1L;
        private Integer followUpType = 1;
        private String content = "Called customer";
        private Long executorId = 1L;
        private LocalDateTime followUpTime = LocalDateTime.now();
        private LocalDateTime nextFollowUpTime;

        public FollowUpRecordBuilder id(Long v) { this.id = v; return this; }
        public FollowUpRecordBuilder customerId(Long v) { this.customerId = v; return this; }
        public FollowUpRecordBuilder followUpType(Integer v) { this.followUpType = v; return this; }
        public FollowUpRecordBuilder content(String v) { this.content = v; return this; }
        public FollowUpRecordBuilder executorId(Long v) { this.executorId = v; return this; }
        public FollowUpRecordBuilder followUpTime(LocalDateTime v) { this.followUpTime = v; return this; }
        public FollowUpRecordBuilder nextFollowUpTime(LocalDateTime v) { this.nextFollowUpTime = v; return this; }

        public FollowUpRecord build() {
            FollowUpRecord r = new FollowUpRecord();
            r.setId(id); r.setCustomerId(customerId); r.setFollowUpType(followUpType);
            r.setContent(content); r.setExecutorId(executorId); r.setFollowUpTime(followUpTime);
            r.setNextFollowUpTime(nextFollowUpTime);
            return r;
        }
    }

    public static class SalesOrderBuilder {
        private Long id;
        private String orderNo = "ORD-20260611-001";
        private Long customerId = 1L;
        private Long orgId = 1L;
        private Long phoneStockId = 1L;
        private String imei = "123456789012345";
        private String modelName = "iPhone 15";
        private BigDecimal totalAmount = new BigDecimal("150000");
        private Integer paymentType = 1;
        private Long salesUserId = 1L;
        private Integer status = 1;

        public SalesOrderBuilder id(Long v) { this.id = v; return this; }
        public SalesOrderBuilder orderNo(String v) { this.orderNo = v; return this; }
        public SalesOrderBuilder customerId(Long v) { this.customerId = v; return this; }
        public SalesOrderBuilder orgId(Long v) { this.orgId = v; return this; }
        public SalesOrderBuilder totalAmount(BigDecimal v) { this.totalAmount = v; return this; }
        public SalesOrderBuilder salesUserId(Long v) { this.salesUserId = v; return this; }
        public SalesOrderBuilder status(Integer v) { this.status = v; return this; }
        public SalesOrderBuilder paymentType(Integer v) { this.paymentType = v; return this; }

        public SalesOrder build() {
            SalesOrder o = new SalesOrder();
            o.setId(id); o.setOrderNo(orderNo); o.setCustomerId(customerId);
            o.setOrgId(orgId); o.setPhoneStockId(phoneStockId); o.setImei(imei);
            o.setModelName(modelName); o.setTotalAmount(totalAmount);
            o.setPaymentType(paymentType); o.setSalesUserId(salesUserId); o.setStatus(status);
            return o;
        }
    }

    public static class InstallmentContractBuilder {
        private Long id;
        private String contractNo = "INST-20260611-001";
        private Long orderId = 1L;
        private Long customerId = 1L;
        private Long orgId = 1L;
        private String modelName = "iPhone 15";
        private BigDecimal totalAmount = new BigDecimal("150000");
        private BigDecimal downPayment = new BigDecimal("30000");
        private BigDecimal remainingAmount = new BigDecimal("120000");
        private Integer terms = 6;
        private BigDecimal monthlyPayment = new BigDecimal("20000");
        private BigDecimal paidAmount = BigDecimal.ZERO;
        private Integer remainingPayments = 6;
        private Integer status = 1;
        private LocalDateTime nextPaymentDate;

        public InstallmentContractBuilder id(Long v) { this.id = v; return this; }
        public InstallmentContractBuilder contractNo(String v) { this.contractNo = v; return this; }
        public InstallmentContractBuilder customerId(Long v) { this.customerId = v; return this; }
        public InstallmentContractBuilder terms(Integer v) { this.terms = v; return this; }
        public InstallmentContractBuilder monthlyPayment(BigDecimal v) { this.monthlyPayment = v; return this; }
        public InstallmentContractBuilder paidAmount(BigDecimal v) { this.paidAmount = v; return this; }
        public InstallmentContractBuilder remainingPayments(Integer v) { this.remainingPayments = v; return this; }
        public InstallmentContractBuilder status(Integer v) { this.status = v; return this; }
        public InstallmentContractBuilder nextPaymentDate(LocalDateTime v) { this.nextPaymentDate = v; return this; }

        public InstallmentContract build() {
            InstallmentContract c = new InstallmentContract();
            c.setId(id); c.setContractNo(contractNo); c.setOrderId(orderId);
            c.setCustomerId(customerId); c.setOrgId(orgId); c.setModelName(modelName);
            c.setTotalAmount(totalAmount); c.setDownPayment(downPayment);
            c.setRemainingAmount(remainingAmount); c.setTerms(terms);
            c.setMonthlyPayment(monthlyPayment); c.setPaidAmount(paidAmount);
            c.setRemainingPayments(remainingPayments); c.setStatus(status);
            c.setNextPaymentDate(nextPaymentDate);
            return c;
        }
    }

    public static class PhoneStockBuilder {
        private Long id;
        private String imei = "123456789012345";
        private String brand = "Apple";
        private String model = "iPhone 15";
        private String color = "Black";
        private String storage = "128GB";
        private BigDecimal purchaseCost = new BigDecimal("100000");
        private BigDecimal salePrice = new BigDecimal("150000");
        private Long orgId = 1L;
        private Integer status = 1;

        public PhoneStockBuilder id(Long v) { this.id = v; return this; }
        public PhoneStockBuilder imei(String v) { this.imei = v; return this; }
        public PhoneStockBuilder brand(String v) { this.brand = v; return this; }
        public PhoneStockBuilder model(String v) { this.model = v; return this; }
        public PhoneStockBuilder orgId(Long v) { this.orgId = v; return this; }
        public PhoneStockBuilder status(Integer v) { this.status = v; return this; }

        public PhoneStock build() {
            PhoneStock s = new PhoneStock();
            s.setId(id); s.setImei(imei); s.setBrand(brand); s.setModel(model);
            s.setColor(color); s.setStorage(storage); s.setPurchaseCost(purchaseCost);
            s.setSalePrice(salePrice); s.setOrgId(orgId); s.setStatus(status);
            return s;
        }
    }

    public static class SysRoleBuilder {
        private Long id;
        private String roleName = "Sales";
        private String roleCode = "SALES";
        private Integer status = 1;

        public SysRoleBuilder id(Long v) { this.id = v; return this; }
        public SysRoleBuilder roleName(String v) { this.roleName = v; return this; }
        public SysRoleBuilder roleCode(String v) { this.roleCode = v; return this; }

        public SysRole build() {
            SysRole r = new SysRole();
            r.setId(id); r.setRoleName(roleName); r.setRoleCode(roleCode); r.setStatus(status);
            return r;
        }
    }
}
