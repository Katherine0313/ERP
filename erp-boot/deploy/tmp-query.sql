SELECT o.id, o.order_no, o.customer_id, o.customer_name, o.saler_id, o.saler_name, o.biz_date,
       o.total_qty, o.total_amount, o.tax_amount, o.total_tax_amount, o.discount_amount, o.final_amount,
       o.status, o.execute_status, o.out_status,
       (SELECT COUNT(*) FROM sales_order_item i WHERE i.order_id=o.id AND i.is_deleted='0') AS item_cnt,
       (SELECT GROUP_CONCAT(CONCAT(i.id,':',i.sku_id,':',i.qty,':',i.unit_id) ORDER BY i.line_no) FROM sales_order_item i WHERE i.order_id=o.id AND i.is_deleted='0') AS items,
       (SELECT COUNT(*) FROM sales_return r WHERE r.source_order_id=o.id) AS rc,
       fr.order_amount, fr.received_amount, fr.return_amount
FROM sales_order o
LEFT JOIN finance_receivable fr ON fr.source_id=o.id AND fr.source_type='SALES_ORDER'
WHERE o.channel='MANUAL' AND o.status='1' AND o.execute_status='0' AND o.out_status='0'
  AND o.is_deleted='0' AND o.discount_amount=0
  AND NOT EXISTS (SELECT 1 FROM sales_return r WHERE r.source_order_id=o.id)
ORDER BY o.id DESC LIMIT 10;
