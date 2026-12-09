ALTER TABLE tb_pagamento
    ADD COLUMN IF NOT EXISTS stripe_payment_intent_id varchar(255),
    ADD COLUMN IF NOT EXISTS ultimo_evento_stripe varchar(255),
    ADD COLUMN IF NOT EXISTS motivo_falha varchar(1000);

CREATE INDEX IF NOT EXISTS ix_pagamento_pedido_status
    ON tb_pagamento (pedido_id, status);

CREATE INDEX IF NOT EXISTS ix_pagamento_stripe_payment_intent
    ON tb_pagamento (stripe_payment_intent_id);
