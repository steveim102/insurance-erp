create table t_sample_agent (
    agnt_id           varchar(10) primary key,
    agnt_nm           varchar(50) not null,
    frst_cret_user_id varchar(20) not null,
    frst_cret_dtm     timestamp   not null,
    last_chng_user_id varchar(20) not null,
    last_chng_dtm     timestamp   not null
);

create table t_sample_contract (
    cntr_no           varchar(10) primary key,
    agnt_id           varchar(10) not null references t_sample_agent (agnt_id),
    frst_cret_user_id varchar(20) not null,
    frst_cret_dtm     timestamp   not null,
    last_chng_user_id varchar(20) not null,
    last_chng_dtm     timestamp   not null
);
