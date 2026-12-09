package com.campus.ershou.order;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ShipmentMapper {

    String DISCLAIMER = "这不是真实快递单，仅用于课堂演示";

    @Select("""
            SELECT order_id, tracking_no, status, disclaimer, created_by, created_at, updated_at
            FROM order_shipments
            WHERE order_id = #{orderId}
            """)
    ShipmentRow findByOrder(long orderId);

    @Insert("""
            INSERT INTO order_shipments (order_id, tracking_no, status, disclaimer, created_by)
            VALUES (#{orderId}, #{trackingNo}, 'PICKED_UP', #{disclaimer}, #{createdBy})
            """)
    int insert(ShipmentRow row);

    @Update("""
            UPDATE order_shipments
            SET status = #{to}
            WHERE order_id = #{orderId} AND status = #{from}
            """)
    int advance(@Param("orderId") long orderId, @Param("from") String from, @Param("to") String to);
}
