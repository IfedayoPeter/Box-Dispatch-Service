INSERT INTO box (txref, weight_limit, battery_capacity, state, version) VALUES
  ('BOX-0001', 500, 100, 'IDLE', 0),
  ('BOX-0002', 400,  75, 'IDLE', 0),
  ('BOX-0003', 300,  50, 'LOADING', 0),
  ('BOX-0004', 200,  90, 'LOADED', 0),
  ('BOX-0005', 500,  15, 'IDLE', 0),
  ('BOX-0006', 250,  25, 'IDLE', 0),
  ('BOX-0007', 500,  60, 'DELIVERING', 0),
  ('BOX-0008', 350,  80, 'DELIVERED', 0),
  ('BOX-0009', 450,  40, 'RETURNING', 0),
  ('BOX-0010', 500,  20, 'IDLE', 0);

INSERT INTO item (name, weight, code, box_id) VALUES
  ('Medicine_A', 70, 'MED_A_001', (SELECT id FROM box WHERE txref = 'BOX-0003')),
  ('Bandages-01', 50, 'BND_01', (SELECT id FROM box WHERE txref = 'BOX-0003'));

INSERT INTO item (name, weight, code, box_id) VALUES
  ('Vaccine_B', 200, 'VAC_B_002', (SELECT id FROM box WHERE txref = 'BOX-0004'));
