package com.campus.ershou.order;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface InvoiceMapper {

    String DISCLAIMER = "这不是真实发票，不能用于报销或纳税";
    String TAX_NO = "91110000MOCK00000X";
    String ISSUER = "校园二手交易平台（模拟开票方）";

    @Select("""
            SELECT id, order_id, invoice_no, goods_title, amount, tax_no, issuer_name, status, disclaimer, issued_at, voided_at
            FROM mock_invoices
            WHERE order_id = #{orderId}
            """)
    InvoiceRow findByOrder(long orderId);

    @Insert("""
            INSERT INTO mock_invoices (order_id, invoice_no, goods_title, amount, tax_no, issuer_name, status, disclaimer)
            VALUES (#{orderId}, #{invoiceNo}, #{goodsTitle}, #{amount}, #{taxNo}, #{issuerName}, 'ISSUED', #{disclaimer})
            """)
    int insert(InvoiceRow row);

    @Update("""
            UPDATE mock_invoices
            SET status = 'VOID', voided_at = CURRENT_TIMESTAMP(3)
            WHERE order_id = #{orderId} AND status = 'ISSUED'
            """)
    int voidIssued(long orderId);
}
