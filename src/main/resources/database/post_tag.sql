create table post_tag
(
    id  bigint auto_increment comment '标签id'
        primary key,
    tag varchar(128) not null comment '标签',
    constraint uk_tag
        unique (tag)
);

INSERT INTO DZBlog.post_tag (id, tag) VALUES (55, 'Redis');
INSERT INTO DZBlog.post_tag (id, tag) VALUES (33, '内存管理');
INSERT INTO DZBlog.post_tag (id, tag) VALUES (76, '复习');
INSERT INTO DZBlog.post_tag (id, tag) VALUES (53, '日志');
INSERT INTO DZBlog.post_tag (id, tag) VALUES (32, '死锁');
INSERT INTO DZBlog.post_tag (id, tag) VALUES (56, '笔试题');
