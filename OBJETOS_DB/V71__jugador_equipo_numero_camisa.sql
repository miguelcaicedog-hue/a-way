CREATE INDEX player_equipo_numero_camisa_idx
    ON player (team_entry_id, numero_camisa) TABLESPACE ts_away;
