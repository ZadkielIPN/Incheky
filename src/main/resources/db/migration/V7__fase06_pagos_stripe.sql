ALTER TABLE pedidos
    MODIFY estado enum ('PENDIENTE_PAGO','PAGADO','CANCELADO','EXPIRADO') NOT NULL;

ALTER TABLE transiciones_pedido
    MODIFY estado_anterior enum ('PENDIENTE_PAGO','PAGADO','CANCELADO','EXPIRADO') NULL,
    MODIFY estado_nuevo enum ('PENDIENTE_PAGO','PAGADO','CANCELADO','EXPIRADO') NOT NULL;

CREATE TABLE pagos_pedido (
    id bigint NOT NULL AUTO_INCREMENT,
    pedido_id bigint NOT NULL,
    estado varchar(32) NOT NULL,
    stripe_session_id varchar(255) NULL,
    stripe_payment_intent_id varchar(255) NULL,
    checkout_url text NULL,
    importe decimal(10,2) NOT NULL,
    moneda char(3) NOT NULL,
    importe_reembolsado decimal(10,2) NOT NULL DEFAULT 0.00,
    expires_at datetime(6) NOT NULL,
    fecha_creacion datetime(6) NOT NULL,
    fecha_actualizacion datetime(6) NOT NULL,
    version bigint NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_pagos_stripe_session UNIQUE (stripe_session_id),
    CONSTRAINT uk_pagos_stripe_payment_intent UNIQUE (stripe_payment_intent_id),
    CONSTRAINT fk_pagos_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id),
    CONSTRAINT ck_pagos_importe CHECK (importe >= 0),
    CONSTRAINT ck_pagos_reembolsado CHECK (importe_reembolsado >= 0)
) ENGINE=InnoDB;

CREATE INDEX idx_pagos_pedido_id
    ON pagos_pedido (pedido_id, id);

CREATE TABLE stripe_webhook_events (
    event_id varchar(255) NOT NULL,
    event_type varchar(100) NOT NULL,
    fecha_procesamiento datetime(6) NOT NULL,
    PRIMARY KEY (event_id)
) ENGINE=InnoDB;
