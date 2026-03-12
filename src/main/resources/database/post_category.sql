create table post_category
(
    id       bigint auto_increment comment '类型id'
        primary key,
    category varchar(128) not null comment '分类',
    constraint uk_category
        unique (category)
);

INSERT INTO DZBlog.post_category (id, category) VALUES (51, 'Redis');
INSERT INTO DZBlog.post_category (id, category) VALUES (47, '操作系统');
INSERT INTO DZBlog.post_category (id, category) VALUES (26, '数据库');
INSERT INTO DZBlog.post_category (id, category) VALUES (49, '本站记录');
INSERT INTO DZBlog.post_category (id, category) VALUES (72, '计算机网络');
INSERT INTO DZBlog.post_category (id, category) VALUES (52, '面试');
