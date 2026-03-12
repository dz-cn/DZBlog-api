create table post
(
    id           bigint auto_increment comment 'id'
        primary key,
    title        varchar(255)                        not null comment '标题',
    content      text                                not null comment '内容',
    publish_time timestamp default CURRENT_TIMESTAMP not null comment '发布时间',
    update_time  timestamp default CURRENT_TIMESTAMP not null comment '最后一次更新时间',
    summary      varchar(255)                        not null comment '摘要',
    cover        varchar(255)                        not null comment '封面',
    view_count   bigint    default 0                 not null comment '阅读量',
    category_id  bigint                              not null comment '分类id',
    tag_id       bigint                              not null comment '标签id'
);

INSERT INTO DZBlog.post (id, title, content, publish_time, update_time, summary, cover, view_count, category_id, tag_id) VALUES (65, '内存管理', '## 1、内存管理介绍
操作系统的内存管理主要负责内存的分配和回收，另外地址转换也就是将逻辑地址转换为相应的物理地址等功能也是操作系统内存管理的事情。

## 2、内存管理机制与方式
内存管理机制​简单的分为 **连续分配管理方式** 和 **非连续分配管理方式** 这两种。连续分配管理方式是指为一个用户程序分配一段连续的内存空间，常见的如 **块式管理**。同样的，非连续分配管理方式，允许一个程序使用的内存分布在离散或者说不相邻的内存空间中，常见的有 **页式管理** 、 **段式管理**、**段页式管理**。

1. 块式管理：远古时代的计算机操作系统的内存管理方式。将内存分为几个固定大小的块，每个块只包含一个进程。如果程序需要内存的话，操作系统就分配给它一个块，如果程序运行只需要很小的空间的话，分配的这个块内存很大一部分几乎被浪费了。这些在每个块中未被利用的空间，我们称之为碎片。	

2. 页式管理：把主存分为大小相等且固定的一页一页的形式，页比较小，相比于块式管理，划分粒度更小，提高了内存的利用率，减少了碎片。页式管理通过页表对应逻辑地址和物理地址。
地址转化：
   `逻辑地址 = 页号（Page Number） + 页内偏移（Offset）`
   `物理地址 = 页框号（Frame Number） + 页内偏移（Offset）`

3. 段式管理：页式管理虽然提高了内存利用率，但是页式管理中的页并无任何实际的意义。段式管理把主存分为一段一段的，段是有实际的意义的，每个段顶一了一组逻辑信息，例如，有主程序段、子程序段、数据段、栈段等。段式管理通过段表对应的逻辑地址和物理地址。
地址转换：
   `逻辑地址 = 段号（Segment Number） + 段内偏移（Offset）`
   `物理地址 = 段基址（Base Address） + 段内偏移（Offset）`

4. 段页式管理：段页式管理机制结合了段式管理和页式管理的优点。简单来说，段页式管理机制就是把主存先分成若干个段，每个段又分成若干个页，也就是说 **段页式管理机制** 中段与段之间以及段的内部之间都是离散的。

> 总的来说：页是物理单位，段是逻辑单位。分页可以有效的提高内存的利用率，分段可以更好的满足用户的需求。

## 3、块表和多级页表
快表和多级页表，这两个内容解决了页表管理中很重要的两个问题。
   - 虚拟地址到物理地址的转换要快。
   - 解决当虚拟地址空间大的时候，页表也会很大的问题。

**快表**
  为了提高虚拟机地址到物理地址的转换速度，操作系统在 **页表方案** 基础之上引入了 **快表** 来加速虚拟地址到物理地址的转换。我们可以把快表理解为一种特殊的高速缓冲存储器，其中的内容是页表的一部分或者全部内容。作为页表的 cache ，他的作用与页表相似，但是提高了访问速率。由于采用页表做地址转换，读写内存数据时，CPU 要访问两次主存。有了快表，有时只要访问一次高速缓冲存储器，一次主存，这样可加速查找并提高指令执行速度。
  使用快表之后的地址转换流程是这样的：
   - 根据虚拟地址中的页号查快表。
   - 如果该页在快表中，直接从快表中读取相应的物理地址。
   - 如果该页不在快表中，就访问内存中的页表，再从页表中得到物理地址，同时将页表中的该映射表项添加到快表中。
   - 当快表填满后，又要登记新页时，就按照一定的淘汰策略淘汰掉快表中的一个页。

**多级页表**
  引入多级页表的目的主要是为了避免把全部页表一直放在内存中占用过多的空间，特别是那些根本不需要的页表就不要保留在内存中。多级页表属于时间换空间的经典场景。

## 4、分页机制和分段机制的共同点和区别

**相同点**：
- 分页机制和分段机制都是为了提高内存利用率，减少内存碎片化。
- 页和段都是离散存储的，所以两者都是离散分配内存的方式。但是，每个页和段中的内存是连续的。

**不同点**：
- 页的大小是固定的，由操作系统决定，而段的大小不固定，取决于我们当前运行的程序。
- 分页仅仅是为了满足操作系统内存管理的需求，而段是逻辑信息的单位，在程序中可以体现为代码段，数据段，能够更好满足用户的需要。

## 5、逻辑(虚拟)地址和物理地址

**逻辑(虚拟)地址**
  - 由 CPU 在执行程序时生成的地址，是**进程 “看到” 的内存地址**，不直接对应物理内存硬件的实际位置。
  - 进程独立性：每个进程有自己独立的逻辑地址空间，进程 A 的 0x1000 地址和进程 B 的 0x1000 地址毫无关联，避免进程间内存干扰。
  - 非直接访问：逻辑地址无法直接用于访问物理内存，必须先转换为物理地址。

**物理地址**
  - 计算机物理内存（如内存条）硬件本身的真实地址，是**内存芯片引脚能直接识别的地址**，对应内存单元的实际物理位置。
  - 硬件唯一性：物理地址由内存硬件决定，整个系统中每个物理地址唯一，直接对应硬件单元。
  - 直接访问性：只有物理地址能被内存控制器识别，用于读取 / 写入内存数据。

## 6、CPU 寻址

**CPU 寻址**
- 现代处理器使用的是一种称为 **虚拟寻址** 的寻址方式，也就是 CPU 将虚拟地址翻译为物理地址，而完成这个转换工作的是 CPU 中包含的一个被称为 内存管理单元（MMU）的硬件。
- 具体过程：地址拆分、页表查询、地址拼接、内存访问。

## 7、为什么需要虚拟地址空间
1. 如果没有虚拟地址，那么用户程序可以访问任意内存，寻址内存的每个字节，这样就很容易破坏系统，造成操作系统的崩溃。
2. 如果没有虚拟地址想要同时运行多个程序特别困难，比如想同时运行一个微信和一个QQ音乐，微信运行时，为 1xxx 的地址赋值后，QQ音乐也同样给内存 1xxx 赋值，那么 QQ 音乐对内存的赋值就会覆盖之前的值，导致微信程序的崩溃。​	
3. 有虚拟地址后，程序可以使用一系列相邻的虚拟地址来访问物理内存中不相邻的大内存缓冲区。程序可以使用一系列虚拟地址来访问大于可用物理地址内存的内存缓冲区，也就是当物理内存不够使用时，内存管理器会将物理内存页（通常大小 4 KB）保存到磁盘文件。数据或代码页会根据需要在物理内存与磁盘之间移动。
4. 不同进程使用的虚拟地址彼此之间隔离。一个进程中的代码无法更改正在由另一个进程或操作系统使用的物理内存。', '2025-12-12 19:25:22', '2025-12-13 19:28:11', '1、内存管理介绍操作系统的内存管理主要负责内存的分配和回收，另外地址转换也就是将逻辑地址转换为相应的物理地址等功能也是操作系统内存管理的事情。2、内存管理机制与方式内存管理机制​简', 'http://123.57.144.143:9000/dz-blog/826fe5d723184dc5f40624fe2418a9b2.png', 31, 47, 33);
INSERT INTO DZBlog.post (id, title, content, publish_time, update_time, summary, cover, view_count, category_id, tag_id) VALUES (66, '死锁的处理', '
  死锁的描述：死锁描述的是这样一种情况，多个进程/线程同时被阻塞，他们中的一个或全部都在等待某个资源被释放，但他们都会因为不能获得自己所需的资源去继续运行而无法释放自己当下占有的资源，并且一直处于这样的僵持状态，这就是死锁。

## 一、产生死锁的四个必要条件
- 互斥条件：资源必须处于非共享模式，即：一次只有一个进程可以使用。如果另一个进程申请该资源，那么必须等待直到该资源被释放为止。

- 请求和保持条件 ：一个进程至少占有了一个资源，并等待另一个资源，而该资源被其它线程所占有。

- 不可抢占条件 ： 资源不能被抢占。只能在持有资源的进程完成任务后，该资源才会被释放。

- 循环等待条件 ：一组进程`{P0,P1,...,Pn}` `P0` 等待的资源被 `P1`占有，`P1` 等待的资源被`P2` 占有，最后 `Pn` 等待的资源被 `P1`占有，形成循环等待的情况。

> 这四个条件是产生死锁的 **必要条件** ，也就是说只要系统发生死锁，这些条件必然成立，而只要让上述条件之一不满足，就不会产生死锁。

## 二、解决死锁的方法

### 2.1 死锁的预防
  是采用某种策略，**限制并发进程对资源的请求**，从而使得死锁的必要条件在系统执行的任何时间都不满足。只要破坏四个必要条件中的一个就能够预防死锁的发生。
​
1. 破坏**互斥条件**：使得资源可以同时被访问，这种是最简单的方法，磁盘可以用这种方法管理，但是系统中的很多资源**往往是不能被同时访问的**，所以这种做法在大多数场合是行不通的。

2. 破坏**不可抢占条件** ：也就是说，可以采用 **剥夺式调度算法** ，但是，这种调度算法实现起来比较复杂，并且一个资源在被使用一段时间后被抢占，可能导致进程前一段时间的工作失效，还可能因为反复申请和释放资源导致进程的执行被无限期的推迟，既增加了系统开销，也降低了吞吐量。所以，一般比较实用的预防死锁的方法是，通过破坏第二个条件和第四个条件。 

3. 破坏**请求保持条件**：采用静态分配策略就是指一个进程必须在执行前就申请到它所需要的全部资源，否则直到它所要的资源得到满足后才开始运行。进程要么占有所有资源开始运行，要么不占有资源，不会出现一些资源等待一些资源的情况。
静态分配策略逻辑简单，实现也很容易，但这种策略 **严重地降低了资源利用率**，因为在每个进程所占有的资源中，有一些资源是在比较靠后的执行时间里才用的，甚至有些资源是在额外的情况下才使用的，这样就可能造成一个进程占有了一些 **几乎不用的资源而是使用其他需要该资源的进程产生等待** 的情况。

4. 破坏**循环等待**条件，采用层次分配策略，在层次分配策略下，所有的资源被分成了多个层次，一个进程得到某一次的一个资源后，它只能再申请较高一层的资源；当一个进程要释放某层的一个资源时，必须先释放所占用的较高层的资源，这种策略，是不能可能出现循环等待链的，因为那样的话，就出现了已经申请了较高层的资源，反而去申请了较低层的资源，不符合层次分配策略。

### 2.2 避免死锁
**避免死锁** ：是系统在分配资源时，根据资源的使用情况**提前做出预测**，从而**避免死锁的发生**

死锁的避免的角度是允许系统中**同时存在四个必要条件**，只要掌握并发进程中与每个进程有关的资源动态申请情况，做出 **明智合理的选择**，仍可以避免死锁，因为四大条件仅仅是产生死锁的必要条件。

可以将系统分为 **安全状态** 和 **不安全状态** ，每当为申请者分配资源前，先检测系统状态，如果把系统资源分配给申请者会产生死锁，则拒绝分配，否则接受申请，并为它分配资源。

> 安全状态，如果操作系统能够保证所有进程在有限时间内得到需要的全部资源，否则是不安全状态

避免死锁的算法是，**银行家算法** ，也就是：当一个线程申请使用资源时，**银行家算法** 通过 **试探** 分配给该进程资源，然后通过 **安全性算法** 分析分配后系统是否处于安全状态，若处于不安全状态，则试探分配作废，让该进程继续等待，若能够进入安全状态，则就**真的分配资源给该进程**

### 2.3 死锁的检测

​**检测死锁** ：是指系统设有**专门的机构**，当死锁发生时，该机构能够检测死锁的发生，并精确地确定与死锁有关的进程和资源。这种方法对资源的分配不加以限制，也不采取死锁避免的措施，但系统会**定时地运行一个 “死锁检测” 的程序**，判断系统内是否出现死锁，如果检测到系统发生了死锁，再采取措施去解除它。可以利用 **进程-资源分配图** 是否又环路来检测死锁，但是，有环路不一定死锁。

### 2.4 死锁的解除

**解除死锁** ：是与检测相配套的一种措施，用于**将进程从死锁状态下解脱出来**
当死锁检测程序检测到存在死锁发生时，应设法让其解除，让系统从死锁中恢复过来。

- 立即结束所有进程的执行，重新启动操作系统，方法简单，但是之前的工作全部作废，损失很大。

- 撤销涉及死锁的所有进程，解除死锁后继续运行，彻底打破死锁的循环等待条件，付出的代价也较大，例如一个进程计算了很长时间，由于被撤销，部分结果也被消除，重新执行就要再次计算。

- 逐个撤销涉及死锁的进程，回收资源直到死锁解除

- 抢占资源，从涉及死锁的一个或几个进程中抢占资源，再把夺到的资源分配出去，直到死锁解除。', '2025-12-12 19:27:15', '2025-12-12 19:27:15', '死锁的描述：死锁描述的是这样一种情况，多个进程/线程同时被阻塞，他们中的一个或全部都在等待某个资源被释放，但他们都会因为不能获得自己所需的资源去继续运行而无法释放自己当下占有的资源，并且一直处于', 'http://123.57.144.143:9000/dz-blog/caf8d0675a242b9f71d7472268c40884.png', 37, 47, 32);
INSERT INTO DZBlog.post (id, title, content, publish_time, update_time, summary, cover, view_count, category_id, tag_id) VALUES (72, '更新日志', '## 前言
目前本站创建的基本差不多了，虽然没有申请`SSL`证书和域名，但是，
相信后期<span alt="rainbow">马车</span>什么的<span alt="glow">终将</span>会有的。

## 以下是本站目前更新的时间线（<span alt="hollow">总览大局</span>）：
<div alt="timeline">
    <div alt="timenode">
        <div alt="meta">2025.10.23 这是一个重要的日子：本站正式开始立项</div>
        <div alt="body">
            在这一天，我看到了以为博主写的博客的网站，看到里面的内容以及里面的学习记录
            以及里面的一些生活上的记录，很是喜欢，同时，有了想真正要一个属于自己的网站
           （<span alt="hide">之前总是完成作业而草草收场</span>）。于是，从这天起，
            我开始了<span alt="emp">网站的搭建之旅</span>。
        </div>
    </div>
    <div alt="timenode">
        <div alt="meta">2025.10.25 开始搭建博客（<span alt="hide">并非本站</span>）</div>
        <div alt="body">
             我利用 Hexo 的博客框架配合 GitHub Pages 快速搭建了一个静态的博客网站。
        </div>
    </div>
    <div alt="timenode">
        <div alt="meta">2025.11.1 正式放弃静态博客网站，创建本站 q(≧▽≦q)</div>
        <div alt="body">
             我由于想要自定义一些东西，发现主题并不支持，弄了一个上午，也没弄好，最终不了了之，于此
             我便决心放弃静态博客网站，开始创建本站，高度自定义，但是样式还是参考静态网站的。
        </div>
    </div>
    <div alt="timenode">
        <div alt="meta">2025.11.7 本站前端大框架基本完成，后端正式开始开发</div>
        <div alt="body">
             前端基本确立使用的图形库和组件库，且基本的框架结构已经搭载完毕，开始后端开发
        </div>
    </div>
    <div alt="timenode">
        <div alt="meta">2025.11.19 本站正式开始运行于服务器（<span alt="hide">初步运行，非常简陋</span>）</div>
        <div alt="body">
             前端基本确立使用的图形库和组件库，且基本的框架结构已经搭载完毕，开始后端开发
        </div>
    </div>
    <div alt="timenode">
        <div alt="meta">2025.12.14 基本功能已经完成</div>
        <div alt="body">
             今天，终于是完成并优化了本站的前后端的基本功能，主要是对后端请求的优化和限制。
        </div>
    </div>
    <div alt="timenode">
        <div alt="meta">2025.12.17 完成了整体机构的升级</div>
        <div alt="body">
             实现了后端架构的升级，并嵌入AI模块，文章总结以及时间轴语言，默认都有AI生成。
        </div>
    </div>
</div>

## 留言1：2025/12/14 [9:21]
目前，本站的主要作用是用于博客文章的记录，生活小事的记录，用于给后来的我看 (～￣▽￣)～，不知道以后，这些功能是否有所改变。为了方便（<span alt="hide">不想做后台</span>），目前所有人都能看见创作和编辑页面，但是，并<span alt="wavy">未对外开发</span>。

## 留言1：2025/12/17 [8:49]
目前添加了AI的功能，仅限文章的简介以及时间轴的生成利用了AI的交互功能。', '2025-12-14 09:30:19', '2025-12-17 09:01:36', '本文记录了作者自2025年10月23日立项创建个人网站的过程，历经技术选型、前后端开发及AI功能集成，于12月17日完成架构升级。当前网站主要用于博客与生活记录，功能尚简陋，未正式开放，但已引入AI生成文章简介与时间轴。
', 'http://123.57.144.143:9000/dz-blog/645c4df3e7113d22604f174889c8f29f.png', 37, 49, 53);
INSERT INTO DZBlog.post (id, title, content, publish_time, update_time, summary, cover, view_count, category_id, tag_id) VALUES (76, '2025年秋招-美团-技术岗-第二批笔试', '本算法原题链接：[牛客网-2025年秋招-美团-技术岗-第二批笔试](https://www.nowcoder.com/exam/test/94026105/detail?pid=63317389&examPageSource=Company&subTabName=written_page&testCallback=https%3A%2F%2Fwww.nowcoder.com%2Fexam%2Fcompany%3FcurrentTab%3Drecommand%26jobId%3D100%26tagIds%3D179&testclass=软件开发)

## 算法一：数组制进二

参考评论区大佬思想：[Bren_ - 个人主页动态 - 牛客网](https://www.nowcoder.com/users/598084653)
首先，对于原题目来说，出现了 $a_i$ | $x$ 以及 $a_i$ & $x$ 两个特殊的内容。由此可以想到：

`a + b = (a | b) + (a \\& b)`

这个公式，根据这个公式推导出一下内容：

1. `arr = {a_1, a_2, a_3};`
2. 这里假设x只需要跟`a_1`和`a_2`做运算
3. `arr = {a_1 | x, a_2, a_3}; x = a_1 & x`
4. `arr = {a_1 | x, a_2 | (a_1 & x), a_3}; x = (a_1 & x) & a_2` 
5. 此时：`sum = a_1|x + a_2|(a_1 & x) + a_3` 
6. `finally[sum] + finally[x] = (a_1 | x) + (a_2 | (a_1 & x)) + a_3 + finally[x]` 【两边同时加上 `finally[x] = ((a_1 & x) & a_2)`】
7. 根据 `a + b = (a | b) + (a & b)` 可以化简得到【本题利用的是从右边推导左边】
8. `finally[sum] = a_1 + a_2 + a_3 + x - finally[x]`

则，问题及转化为：当 `x` 最小时，`x - finally[x]` 的最大值，而如果最初不是只跟$a_1$ 和 $a_2$ 做运算，那么 $finally[x] = *a_i\\&x$ `*` 表示任意多个$a_i$ 相 `&` 的结果。
那么也就是可以使被减数最小的x的最大值（因为`x`对`finally[sum]`也有贡献，因此要求`x`的最大值）
由于是任意次数的，因此，只要让 `x` 与上任意次数的数组中的元素，保证被减数的结果为 0 ，同时 x 是最大值，那么就很简单了。例如：数组：01、10、11，如果数组中，其中一位数字的二进制的该位为 0 那么那么 x 对应的改位为 1 ，就能保证，该位一定能 `&` 出一位 0 ，即，改为一定能通过有限次数的 `&` 操作，使得该位为 0。也即是：

```txt
     [1] [2] [3]
a_1   0   1   1
a_2   1   0   1
a_3   1   1   1
 x    1   1   0  > 因为[1] [2] 都存在 0 ，因此 x 的[1] [2] 是 1 保证最大，[3] 不存在 0，x 的[3] 只能为 0
```



算法题解：

```java
import java.util.*;
public class Main {
    static Scanner sc = new Scanner(System.in);
    public static void main(String[] args) {
        int t = sc.nextInt();
        while(t-- > 0) {
            int n = sc.nextInt();
            String[] arr = new String[n];
            int len = 0;
            long res = 0;
            for(int i = 0;i < n;i++) {
                int tn = sc.nextInt();
                res += tn;
                arr[i] = Integer.toBinaryString(tn);
                len = Math.max(arr[i].length(),len);
            }
            StringBuilder ans = getStringBuilder(len, arr);
            int x = Integer.parseInt(ans.toString(),2);
            res += x;
            System.out.println(res + " " + x);
        }
    }
    private static StringBuilder getStringBuilder(int len, String[] arr) {
        StringBuilder ans = new StringBuilder();
        for(int i = 0;i < arr.length;i++) {
            if(arr[i].length() < len) {
                int diff = len - arr[i].length();
                while(diff -- > 0) arr[i] = "0" + arr[i];
            }
        }
        for(int i = 0; i < len; i++) {
            boolean isZroe = false;
            for (int j = 0;j < arr.length && !isZroe;j++)
                if (arr[j].charAt(i) == \'0\') isZroe = true;
            if(isZroe) ans.append(1);
            else ans.append(0);
        }
        return ans;
    }
}
```



## 算法二：数组同构

参考评论区大佬思想：[龙客 - 个人主页动态 - 牛客网](https://www.nowcoder.com/users/555735118)

思路：由于每次进行 `g` 运算后，所得到的数字最大为 63（因为长整型二进制最多有 63 个 1）。因此，当第一次筛选完毕后，两个数组中没有进行配对的一定需要进行一次 `g`，而一个数进行一次  `g` 操作，一定**小于等于63 **，因此：

- 第一次筛选：对于两个数组中，没有配对的数字，就筛选出**大于 63 的数字**进行 `g` 操作（因为小于 63 的可能由于大于 63 的进行 `g` 操作后配对）。
- 第二次筛选：同理，在第一次筛选的基础上，由于1 - 63 中，二进制位数中的 1 最多有 6 个，因此，第二次筛选只需要选择 **大于 6 的数字**，因为与第一次筛选的原理一样，在没有配对的中，一定有一个数进行 `g` 操作，而一旦 `g` 操作后，一定小于 6，所以直接把所有大于 6 的全部进行一次 `g` 操作即可。
- 第三次筛选：同理，1 - 6 中，二进制位数中的 1 最多有 2 个，第三次筛选只需要选择 **大于 2 的数字**。
- 最后：在第三次筛选后，数组中只剩下没有配对的 1 和 2 了，那么把所有的 2 全部进行一次 `g` 操作，与 1 配对即可。

代码如下：

```java
import java.io.*;
import java.util.*;

public class Main {
    // 快读、快写
    static BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
    static BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(System.out));
    
    public static void main(String[] args) throws IOException {
        int t = Integer.parseInt(br.readLine());
        while(t-- > 0) {
            int n = Integer.parseInt(br.readLine());
            Long[] array = Arrays.stream(br.readLine().split(" ")).map(Long::parseLong).toArray(Long[]::new);
            
            // 这里之所以使用一个 Map 集合，是因为可以使用正负和零来表示数字的归属
            Map<Long,Long> map = new HashMap<>();
            for(int i = 0;i < n;i++) {
                map.put(array[i],map.getOrDefault(array[i],0L) + 1);
            }

            array = Arrays.stream(br.readLine().split(" ")).map(Long::parseLong).toArray(Long[]::new);
            
            for(int i = 0;i < n;i++) {
                map.put(array[i],map.getOrDefault(array[i],0L) - 1);
            }

            long ans = 0;
            // 一级降维：因为，在去除两个数组中都存在的数字之后，说明最大值至少要 g 一次，
            // 而 g 之后的最大值为 63 因为
            // 最大值的二进制最多有 63 个 1，因此 一旦 g 之后，必然 <= 63，所以，把 > 63 的全部 g 一次
            int[] res1 = new int[64];
            for(Map.Entry<Long, Long> p : map.entrySet()) {
                long key = p.getKey();
                
                // 这里进行筛选，如果 value 为 0 表示，要么两个数组拥有的数量一样，要么都没有，总之就是被
                // 抵消了，后面类似就赘述了
                long value = p.getValue();

                if(key > 63) {
                    // 如果 > 63 那么直接 g
                    res1[Long.bitCount(key)] += (int) (value);
                    ans += Math.abs(value);
                } else {
                    res1[(int)key] += (int)(value);
                }

            }

            // 二级降维：同理，在最大值为 63 的情况下，二进制最多有 6 个 1，也即是最大值为 6
            int[] res2 = new int[7];
            for(int i = 1;i < 64;i++) {
                int value = res1[i];

                if(i > 6) {
                    res2[Integer.bitCount(i)] += value;
                    ans += Math.abs(value);
                } else {
                    res2[i] += value;
                }
            }

            // 三级降维：同理，在最大值为 6 的情况下，二进制最多有 2 个 1，也即是最大值为 2
            int[] res3 = new int[3];
            for(int i = 1;i < 7;i++) {
                int value = res2[i];

                if(i > 2) {
                    res3[Integer.bitCount(i)] += value;
                    ans += Math.abs(value);
                } else {
                    res3[i] += value;
                }
            }

            // 最后
            ans += Math.abs(res3[2]);
            bw.write(ans + "\\n");
            bw.flush();
        }
        bw.close();
        br.close();
    }
}
```', '2025-12-19 20:49:25', '2025-12-19 20:49:09', '文章解析两道算法题：第一题通过位运算与数学公式推导，优化求解最大x值；第二题利用多次筛选与g操作处理数组同构。两题均涉及位运算及策略优化，提升效率。', 'http://123.57.144.143:9000/dz-blog/8d4f08e3dd05f43e5f6957831c11e043.png', 16, 52, 56);
INSERT INTO DZBlog.post (id, title, content, publish_time, update_time, summary, cover, view_count, category_id, tag_id) VALUES (80, '计网期末复习', '<blockquote alt="danger"><p>本次更改仅用于本校的重点，如若想看完整版本，请查看回溯版本或点击链接<a href=\'http://123.57.144.143:81/timeLine/detail/postLine/80/63\'>计算机网络完整版</a></p></blockquote>

## 第一章：概述

##### 电路交换&分组交换

###### 电路交换的特点

- 利用电线进行两两直连，也可以使用 **交换机** 连接多部电话。

- 在使用电路交换打电话之前，**必须先拨号请求建立连接，也即是一条专用的物理通道**，这个资源在双方通信时，不会被其他用户占用，**两个用户始终占用端到端的通信资源**。

- 过程为：建立连接  —— 通话 —— 释放连接

- 线路的传输效率往往很低

###### 分组交换的特点

- 分组交换采用**存储转发**技术，把一个数据报文分成几个组后，在进行传送。通常把要发送的整个数据块称为一个**报文**。在发送一个较长的报文时，将报文划分成更小的等长的数据段，再加上一些必要信息组成**首部**后，就构成了一个**分组**，分组又称为 **包**。分组的首部称为 **包头**。

- 转发分组的过程：路由器收到一个分组，先暂时储存一下，检查其首部，查找转发表，按照首部中的目的地址，找到合适的接口转发出去，把分组交给下一个路由器。

- 分组不必先占用一条端到端的通信资源，分组在哪段链路上传，才占用哪段链路上的通信资源。

- 由于省去了建立连接和释放连接的开销，因此数据的传输效率高。
- 分组交换的优点：高效、灵活、迅速、可靠。缺点：存储转发时需要排队，导致一定的时延；各个分组需要携带一定的控制信息，造成一定的开销；同时还需要专门的管理和控制机制。

##### 计算机网络的性能

- **速率**

  数据的传输速率，也成为**数据率**或者**比特率**。速率的单位是 bit/s 也写为 **bps**。当提到网络的速率时，往往指的是 **额定速率或标称速率**为并非网络实际上运行的速率。

- **带宽**

  ​带宽本来指的是信号具有的频带宽度。**信号带宽** 是指该信号所包含的各种不同频率成分所占据的频率范围。允许通过的信号频带范围就称为该信道的带宽（或者通频带）。**在网络中，带宽表示某通道传送数据的能力**，因此网络带宽表示在单位时间内网络中的某信道所能通过的“最高数据率”，带宽的单位就是数据率的单位，bit/s。

- **吞吐量**

  ​表示在**单位时间内通过某个网络的实际数据量**。以便知道到底有多少数据量能通过网络。吞吐量受到网络带宽和额定速率的限制。

- **时延**

  ​数据从网络的一端传送到另一端所需要的时间。网络的时延有以下几个部分组成：发送时延、传播时延、处理时延、排队时延。

  ​发送时延：数据帧长度(bit) / 发送速率(bit/s)

  ​传播时延：信道长度(m) / 传播速率(m/s)

- **时延带宽积（以比特为单位的链路长度）**

  ​时延带宽积：传播时延 × 带宽

- **往返时间RTT**

  发送时间：数据长度 / 发送速率

  有效数据率：数据长度 / (发送时间 + RTT)

- **利用率**

  信道利用率或者网络利用率过高就会产生非常大的时延

  当前网络的利用率：网络空闲时的时延 / (1-当前网络的时延)

##### 协议与划分层次

协议的概念：为进行网络中的数据交换而建立的规则、标准或约定称为网络协议，也简称协议。

网络协议主要有三要素组成：语法、语义、同步。

> 本章习题：P39


## 第二章：物理层

##### 物理层的作用

尽可能屏蔽掉这些传输媒体和通信手段的差异。

##### 物理层的4个特性

- 机械特性：指明接口所用的接线器的形状和尺寸、引脚数目和排列、固定和锁定装置等。平时常见的各种规格的接插件都有严格的标准化的规定。
- 电气特性：指明在接口电缆的各线条上出现的电压范围。
- 功能特性：知名某条线上出现的某一电平电压的意义。
- 过程特性：指明对于不同功能的各种可能事件的出现顺序。

##### 信道的三种基本方式

- 单向通信：又称为单工通信。
- 双向交替通信：又称半双工通信
- 双向同时通信：又称全双工通信

##### 基本的带通调制方法

调幅、调频、调相

##### 信道复用

​频分复用：频分复用的各路信号在同样的时间占用不同的带宽资源。

​时分复用： 所有用户在不同的时间占用同样的频带宽度。更有利于数字信号的传输。

​同步时分复用：效率低，帧固定分配

​统计时分复用：效率高，帧不是固定分配，而是按需分配。

​波分复用：本质是光的频分复用。（密集波分复用）[光复用器（合波器）、光分器（分波器）]

​码分复用：可以使每个用户在同样的时间使用同样的频带进行通信。由于各用户使用经过特殊挑选的不同码型，因此各用户之间不会造成干扰。码分复用的正交【P70习题】。

> 本章练习题：P70


## 第三章：数据链路层

##### 三个基本问题

###### 封装成帧

​就是**在一段数据的前后分别添加首部和尾部，这样就构成了一个帧**。接收端在收到物理层上交的比特流后，就能根据首部和尾部的标记，从收到的比特流中识别帧的开始和结束。一个帧的帧长等于**数据部分长度加上帧首部和帧尾部的长度**。首部和尾部的一个重要作用就是进行 **帧定界**

​当数据在传输中出现差错时，由于使用了帧定界符，接收端就知道前面收到的数据是个不完整的帧，因此必须丢弃。

###### 透明传输

​由于帧的开始和结束的标记使用专门指明的控制符，因此，所传输的数据中的任意 8 比特的组合一定不允许和用作帧定界的控制字符的比特编码一样，否则就会出现帧定界的错误。**不管从键盘上输入什么字符都可以放在这样的帧中传输过去，因此这样的传输就是透明传输。**而透明这一术语，表示某一个实际存在的事务看起来却好像不存在一样。

​为了解决透明传输的问题，就必须设法使数据中的控制符号“SOH”、“EOT”，在接收端不被解释为控制符号，具体方法是，发送端在的数据链路层在数据中出现控制符的前面插入一个转移字符，而接收端的数据链路层在把数据送到网络层的时候，再删除这个转义字符。这中方法称为，**字节填充或者字符填充。**

###### 差错检测

​比特在传输过程中可能会产生差错，1 变成 0 ，0 变成 1，这就叫作比**特差错**。在一定时间内，传输错误的比特占总比特的比率称为**误码率**。

​**循环冗余检验 CRC**。具体如下：

- 对于给定的多项式，看最高位为是几次方，就给被除数补几个 0，同时除数就是多项式的次方下的 1

- 不是借位相减，而是每一位都是异或运算（相同0，不同1）
- 商是按照最高位（被除数）被除数最高位 1 ，则商 1，最高位 0 ，则商 0
- 余数作为FCS码
- <img src="http://123.57.144.143:9000/dz-blog/aa5dfbd6bf533c409ded33fa784d2622.jpg" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">
 

- 接收端再通过同样的方式，检查得到的**余数**是否为 0

##### CSMA/CD 协议

###### 三个要点

​**多点接入**：就是说名这是总线型网络，许多计算机以多点接入的方式连接在一根总线上。

​**载波监听**：也就是 **边发送边监听**，就是不管在想要发数据之前，还是在发送数据之中，每个站都必须不停地检测信道。

​**碰撞检测**：在发送中检测信道，是为了及时发现如果其他站也在发送，就立即中断本站地发送。这就是碰撞检测。其实就是适配器边发送数据边检测信道上的信号电压变化情况。当两个站同时在总线上发送数据时，总线上的信号电压变化幅度将会增大。当适配器检测到的信号电压变化幅度超过一定的门限阈值时，就会认为总线上至少有两个站同时发送数据，表明产生了碰撞。

###### 工作过程

​		设备准备发送数据时先进入载波监听阶段，若未监听到传输介质上的载波，便立即发送数据，同时持续进行碰撞检测，若全程未检测到碰撞，则一直发送直至数据帧传输完毕；若发送过程中检测到碰撞，会立刻停止发送数据，同时发送人工干扰信号，随后执行二进制指数退避算法等待一段随机时间，再重新进入载波监听阶段；若一开始就监听到载波，则持续循环监听，直至介质空闲后再尝试发送。

###### 争用期

​		以太网规定，一个最短的帧长为 64 字节，即 512 比特。如果要发送的数据非常少，那么必须加入一些填充字节，使帧长不小于 64 字节。对于 10Mbit/s 的以太网，发送 512 比特的时间间隔需要 **51.2us** ，也就是**争用期**。【争用期 = 2 × 传播时延】
            <img src="http://123.57.144.143:9000/dz-blog/18f4364378d4772a890bbedd0887504c.jpg" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">
​		发送数据时，如果在争用期没有发生碰撞，那么后续的数据就一定不会发生冲突，如果发生了碰撞，就一定在发送的前 64 个字节之内，由于检测到碰撞就停止发送数据，这时，发送出去的数据一定小于 64 字节。**因此凡是长度小于64字节的帧都是由于冲突而异常终止的无效帧**

##### 以太网交换机的特点

​**特点**：以太网的交换机实际上就是一个多端口的网桥，每个端口都与一台交换机或者主机相连。并且一般都工作在全双工方式。并且具有并行性，能同时连接多个端口，使多对主机能同时通信（而网桥一次只能分析和转发一个帧）。相互独立的主机都独占传输媒体，无碰撞地传输数据。也就是，每个端口和连接端口的主机构成了一个碰撞域，**具有 N 个端口的以太网交换机的碰撞域共有 N 个**。

​**自学习的作用**：其内部的帧交换表（又称地址表）是通过自学习算法自动逐渐建立起来的。这种交换表实际上就是内容可以**寻址的存储器**。

​**自学习的过程**：交换表最重要的两个项目就是，目的 MAC 地址、转发端口。

<img src="http://123.57.144.143:9000/dz-blog/f38e2614aba935c1a160ee215d257b8b.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

> 本章练习题：P112


## 第四章：网络层

##### IP 数据报的格式
<img src="http://123.57.144.143:9000/dz-blog/0e947771cba8a2a01089c127b1cadcea.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

标识：同一数据报的分片使用同一标识。

标志：只有 2 位有意义 x _ _ 中间位 DF(Don‘t Fragment)：DF = 1，禁止分片，DF  = 0，允许分片。

最低为：MF(More Fragment)：MF = 1，后面“还有分片”，MF=0，代表最后一个分片/没有分片。

片偏移：指出较长分组分片后，某片在原分组中的相对位置。以 8B 为单位

> 在整个传输过程中，IP 数据报报头中的源地址和目的地址都不会发生变化

例子：

<img src="http://123.57.144.143:9000/dz-blog/75b022abb1c7a22eba9e8037eab3b73f.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

##### IP 地址

###### ⭐分类的IP地址（重点）

<img src="http://123.57.144.143:9000/dz-blog/b2f8188e319b9bf608e72aaf4fe1ccb8.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

<img src="http://123.57.144.143:9000/dz-blog/e80faaa622fc4512218c5a20f46dfccf.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

> 地址网段部分不可以全 1 也不可以全 0

###### 网络地址转化：

  在专用网连接到因特网的路由器上安装了NAT软件，安装了NAT软件的路由器叫NAT路由器，他至少拥有一个有效的外部全球唯一的IP地址。



###### 特殊IP地址

<img src="http://123.57.144.143:9000/dz-blog/ebb863d2f12fa2d443bf174a0f465e37.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

###### 子网掩码与子网划分

子网：将分配的 IP 地址进行更小的划分，即：对于 C 类地址，只有最后一项的 8 位 IP 数量，然后，这八位可以把前 n 位继续划分为 网络位，后面的为主机位，此时，更细划分的这 n 位加上C类的固定位，就是分配的 C 类地址的子网的网络位。

子网掩码：将原本 IP 的网络号位数都是 1 ，主机位都是 0 ，将子网掩码与 这个 IP 逐位相与后，得到子网的网络地址。


###### IP 常见题型和练习题
<img src="http://123.57.144.143:9000/dz-blog/a55ad6d53d7c44856f7b93fbeaa50fe5.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

- 练习1：

<img src="http://123.57.144.143:9000/dz-blog/1fe7bc851fb5a4b9c5c3520d30a09923.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

- 练习2：

<img src="http://123.57.144.143:9000/dz-blog/72b81b598249f7c2208ac976fbe7945a.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

- 练习3：

<img src="http://123.57.144.143:9000/dz-blog/58fa048ba70d7559e21f170dd197516a.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

- 练习4：

<img src="http://123.57.144.143:9000/dz-blog/fea251793f24670347626725e60c0bc2.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

- 练习5：

<img src="http://123.57.144.143:9000/dz-blog/677bfef7ee340a084204d16396a7a5be.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

对于练习5的解释：给定的 `255,255,255,192` 这个是子网掩码，因此子网掩码的二进制位数中，1 一定是网络位，0 一定是主机位，因此，前 3 个十进制数字一定是网络为，其子网的前三位十进制一定相同，而最后一个十进制数字分成 8 位 二进制后，是：`1100 0000` 因此，最后一位十进制数字，分成 8 位二进制后，只有前 2 位是 1 ，是网络位，因此其 IP 的最后一位十进制数分成8位二进制后，前 2 位相同的在一个网段，不同的在不同的网段。

> 当然也可以不转化为 2 进制，例如这个IP， `255,255,255,192`，最后一位是 192，直接用 256 - 192 = 64，那么主机号就划分为：0-63，64-127，128-191，因此64 < 71,110 < 127 因此在一个网段中，88在64-127，132在128-191，因此不在一个网段中。



###### 无分类编址 CIDR

CIDR 把网络前缀都相同的连续的IP地址组成一个 “CIDR地址块”。

128.14.35/20 是 128.14.32.0/20 地址块中的一个地址。

CIDR 记法：IP 地址后面加上 “/”，然后写上网络前缀的位数，写多少位，就表示改 IP 的二进制中，前多少位是网络位。

作用：节约资源，将多个子网聚合成一个较大的子网，构成超网，或者路由聚合。

练习：

<img src="http://123.57.144.143:9000/dz-blog/93ebc2fe3dc064cff9952a9761a5d985.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

##### IP层转发分组

**基于终点的转发**

​在互联网上传送和转发数据是基于首部中的目的地址的。在查找IP地址的路由转发表时，不是直接使用目的地址查找。而是使用IP地址中的网络号地址查找下一跳的 IP 地址。本质上，查找转发表的过程，就是寻找前缀匹配的过程。具体来说，将分组表从前缀最长开始查找，只要检查匹配，就不必才再往下查找了。

**最长前缀匹配**

​如果分组转发表中可以找到多个匹配的前缀，那么就应当选择一个前缀最长的作为匹配的前缀。

​**主机路由**：又叫作特定路由。主机路由在转发表中都放在最前面。

​**默认路由**：这就是不论分组的最终目的网络在哪，都由指定的路由R来处理。

##### IP 地址和MAC地址

**MAC地址**

​MAC地址又称为 **硬件地址**或**物理地址**。是**数据链路层**使用的地址。每次传输时，MAC地址的源和目的地址**会一直改变**。MAC地址放在MAC帧的首部，在数据链路层一下使用。

**IP地址**

​IP地址又称为虚拟地址**虚拟地址**或**软件地址**或者**逻辑地址**。是网络层和以上各层使用的地址，是一种逻辑地址。在传输过程中，IP地址的源和目的地址**不会一直改变**。IP地址放在IP数据报的首部，在网络层及其以上使用的是IP地址。

##### ARP 协议

​用于解决**同一个局域网**上的主机或路由器的IP地址和MAC地址的映射问题。

​具体来说：每台主机都设有一个ARP高速缓存，里面存有本局域网上的各个主机和路由器的IP地址到MAC地址的映射表，当发送IP数据报时，则在ARP中查看是否存在主机B的IP地址，存在，那么直接将该MAC地址写入MAC帧，然后通过局域网，将该MAC帧发送到此MAC地址。如果查不到，主机A就自动运行ARP，获取到主机B的MAC地址。

​ARP运行：首先广播一个ARP请求分组，内容是：“我的IP地址时xxx，MAC地址是xxx，我想知道IP地址为xxx的主机的MAC地址”。本局域网上的所有运行ARP的主机都会收到这个请求。如果IP不一致，则不处理这个请求。如果一致，则单播响应一个数据，“我的IP地址是xxx，我的MAC地址是xxx”。A主机在接收后，将其存入到ARP缓存中，并写入MAC帧。

​为了能刷新数据，则有超时时间的设置。

##### 内部网关协议RIP

**基本概念**

​RIP 是内部网关协议IGP中最先得到广泛使用的协议。它的中文译名是路由信息协议。RIP 是一种分布式的基于 **距离向量的路由选择协议**。RIP 协议要求每个路由器都维护一个从它自己到其他每一个目的网络的距离记录**（距离向量）**。协议RIP 的距离也成为**跳数**，并且每经过一个网络，跳数就加 1。RIP 认为好的路由就是它通过的**网络数据最少**。同时 RIP 允许一条路径最多只能包含 15 个网络，因此，当距离等于 16 时即相当于不可达。因此，RIP 只适用于小型互联网。

**距离向量算法**

​注意：**如果距离更大或者距离不变，就不用更新，只有当距离变短了才更新**。好消息传播的快，坏消息传播的慢。

<img src="http://123.57.144.143:9000/dz-blog/df13de27735b2adda0a482496917f6e4.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">


<img src="http://123.57.144.143:9000/dz-blog/9a862e9bbe8f903025d3a3aa2636a37e.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

##### OSPF 的五种分组类型

1. **问候（Hello）分组**，用来发现和维持临站的可达性。
2. **数据库描述分组**，向对方请求发送某些链路状态数据库中的所有链路状态的摘要信息。
3. **链路状态请求分组**，向对方请求发送某些链路状态项目的详细信息。
4. **链路状态更新分组**。
5. **链路状态确认分组**，对链路更新分组的确认。

##### BGP的路由选择顺序

**本地偏好**  》 **AS跳数最少** 》 **热土豆路由选择算法** 》 **BGP标识符数值最小的路由**

> 本章练习题：**P202**


## 第五章：传输层
##### 两个重要的协议

**用户数据报协议（UDP）**、**传输控制协议（TCP）**

##### 运输层的端口

软件端口：是应用层的各种协议进程与运输实体进行层间交互的地点。一个端口号，对应计算机中的一个进程

服务端使用端口号分为两大类：熟知端口号（全球通用端口号）、登记端口号、客户端使用的端口号（短暂端口号）
##### TCP 协议

- TCP 是面向连接（虚连接）的传输层协议。
- 每一个TCP连接只能有两个端点，每一条TCP连接只能是点对点的。
- TCP 提供可靠的交付的服务，无差错、不丢失、按序到达、可靠有序、不丢不重。
- TCP 提供全双工通信
  - 发送缓存，准备发送的数据和已经发送但尚未收到确认的数据
  - 接收缓存，按序到达但尚未被接受应用程序读取的数据和不按序到达的数据

TCP 数据段：

<img src="http://123.57.144.143:9000/dz-blog/2a0fd571323624129f90a614bcb30a40.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

- 序号：在一个TCP连接中传送的字节流中的每一个字节都按顺序编号，本字段表示本报文段所发送数据的第一个字节的序号。
- 确认号：期望收到对方下一个报文段的第一个数据字节的序号。若确认为N，则证明到序号N-1为止，所有的数据都已经正确收到。
- 数据偏移，指的是TCP首部有多长，来告诉接收端数据部分从哪里开始，以4B 为单位，即 1 个数值是 4B
- SYN = 1,ACK = 0 表示请求连接，SYN = 1,ACK = 1 表示接收连接
- RST = 1表示连接出错，需要释放连接并重新连接。

##### 滑动窗口

**核心要点**

核心就是不能使用窗口以外的值，接收端只对按顺序收到的数据中的最高序号给出确认。

数据报文的往返时间：RTT

报文的往返时间：RTTS = (1-a) × (旧RTTS) + a × (新的RTT)

超时重传时间：RTO = RTTS + 4 × RTTD

RTTD = (1 - b) × (旧RTTD) + b × |RTTS - 新的RTT样本|

**Karn 算法**

在计算加权平均RTTS时，只要报文重传了，就不采用其往返时间样本。

修正：报文段每重传一次，就把超时重传时间RTO增大一些。经典的做法是，取新的重传时间为旧的重传时间的2倍。

##### TCP 连接管理

###### 3次握手

<img src="http://123.57.144.143:9000/dz-blog/6ab1a6559cb26f015b1b3c7fa6ce41f9.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

###### 4次挥手

<img src="http://123.57.144.143:9000/dz-blog/fb56a5e1364469313fe894419c5f37a9.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

##### 拥塞控制

出现拥塞的条件，对资源需求的总和 > 可用资源。

拥塞控制有四种方法：

- 慢开始、拥塞避免
- **慢开始**：从小到大逐渐增大注入到网络中的数据字节数。具体就是，当收到确认时，就连续发送多个确认，1，2，4，8 … 其实本质上是，只要收到一个确认，就连续发送两个报文。
- **拥塞避免**：为了防止整张过大引起网络阻塞，还需要设置一个 **慢开始门限**，当窗口大小超过这个限制时，就改用拥塞避免算法。具体就是，每讲过一个往返是间RTT，发送方就增大 1 个，而不是成倍增加。
- 当发生网络拥塞时，立即从0 开始继续重复，并调整 **慢开始门限 ** 发送网络拥塞时的窗口的一半。

<img src="http://123.57.144.143:9000/dz-blog/0a1114ab7e4beec83815ce949841a578.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

- 快重传、快恢复
- **快重传**：要求接收方 **要立即确认**，即使收到了 **失序的报文段**，也要立即发出对已收到的报文段的确认。例如，收到了M1、M2、M4、M5 的报文段，也要发出对M2的确认，即使后面收到了 M6，也继续发出对M2的确认。一旦发送发一连收到3个重复确认，就可以直到现在并没有出现网络阻塞，而是接收方少收到一个报文段，因而立即重传M3。

- **快恢复**：直接从 **慢开始门限值** 开始进行拥塞避免算法 

- 当网络发生阻塞时，立即重传收到的重复确认，并调整 **慢开始门限值**为当前拥塞窗口的值的一半。并能从该值开始进拥塞避免的“加法增大”。

<img src="http://123.57.144.143:9000/dz-blog/ae51583f38cef6a3fb2e614cda120415.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

  > 本章练习题：**P253**

## 第六章：应用层

##### 应用层概述

- 对应用程序的通信提供服务。
- 主要功能：文件传输、访问和管理、电子邮件、虚拟终端、查询服务和远程作业登录
- 应用层的重要协议：FTP、SMTP、POP3、HTTP、DNS

##### 域名系统


<img src="http://123.57.144.143:9000/dz-blog/9dbfba96fa7690f400476c2066fbc608.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

<img src="http://123.57.144.143:9000/dz-blog/dac050e7b91e08789cde57511fb3868e.png" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

**递归查询**：如果主机所询问的本地域名服务器不知道，那么本地域名服务器就以DNS客户的身份，向其他根域名服务器继续发出请求报文，而不是让该主机自己进行下一步的查询。

**迭代查询**：主机与本地服务器之间进行递归查询，当域名服务器收到本地服务器发送的查询请求时，要么给出IP地址，要么告诉本地服务器，下一步应该向哪个服务器查询。（**常用**）

##### FTP 协议

​		用户通过一个客户机程序连接至在远程计算机上运行的服务器程序。依照FTP协议提供服务，进行文件传送的计算机就是FTP服务器。

​		传送请求会打开两个端口：**TCP控制连接端口 21**，**TCP 数据连接端口20**

​		基于TCP的FTP和基于UDP的TFTP，都是文件共享协议中的一大类，即：**复制整个文件**，特点就是，如果要存取一个文件，必须先生成文件的副本如果要修改一个文件，就必须先修改该文件的副本，再将副本传回原节点。



##### URL

格式：协议://主机名:端口/路径



##### 动态主机配置协议DHCP

​		协议软件的编写者，不会把所有的细节都固定在源码中，相反，把所有协议软件参数化，而在协议软件中给这些参数赋值的动作就是**协议配置**。

​		人工配置协议很不方便，因此采用自动的协议配置方法即 **动态主机配置协议 DHCP**，它提供了一种机制，**即插即用联网**，这种机制允许一台计算机加入新的网络和获取IP地址而不用手动参与。

​		DHP 给运行服务器软件而位置固定的计算机指派一个永久的地址，而这个计算机重新启动时其地址不改变。同时需要IP地址的主机在启动时就向DHCP服务器广播，将目的地址改为全 1，同时将源地址设置为全 0，这是该主机就称为 DHCP客户，只有DHCP服务器才会对此报文回答，DCHP 服务器先在其数据库中查询该主机的配置信息，如果查询到，直接返回，如果没有查询到，则从服务器的IP地址池中取一个地址分配给该计算机。【客户端是 发现报文，服务器是体提供报文】

<img src="http://123.57.144.143:9000/dz-blog/541e436fc0f25815f2dedf1f04aa83c3.jpg" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

<img src="http://123.57.144.143:9000/dz-blog/0d6660475b4e3c4edebcf488791c76f1.jpg" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">

<img src="http://123.57.144.143:9000/dz-blog/d8a88e40acd4227ce0bdea46847c4b79.jpg" alt="上传中，请稍后..." style="max-width: 700px; height: auto; border-radius: 8px;">', '2025-12-25 17:46:13', '2026-01-02 16:12:08', '本复习资料系统总结了计算机网络课程的核心知识点，涵盖物理层、数据链路层、网络层、传输层、应用层等内容，包括TCP/IP协议、路由算法、DNS、HTTP、FTP、DHCP等关键协议与技术，适合期末复习与知识点梳理。', 'http://123.57.144.143:9000/dz-blog/afcefdc4af0af2e174ac4d58fa46757a.jpg', 239, 72, 76);
INSERT INTO DZBlog.post (id, title, content, publish_time, update_time, summary, cover, view_count, category_id, tag_id) VALUES (81, '数据库SQL语句末考', '# SQ L 语句填写

## 1、创建和修改表结构

##### 1.1 创建数据库

```mysql
create database xxx
```

##### 1.2 创建表结构

```mysql
create table student(
    son char(10) not null comment \'姓名\',
    source varchar(16) comment \'生源地\',
    ...
);
常用的数据类型：int、char、varchar、tinyint、smallint
```

##### 1.3 修改字段类型

```mysql
alter table student modify clno varchar(8)；
```

##### 1.4 修改字段名

```mysql
alter table student change phone tel char(11); 
```

##### 1.5 新增字段名

```mysql
alter table student add point smallint comment \'入学成绩\';
```

##### 1.6 删除字段名

```mysql
alter table student drop pwd;
```

## 2、简单select语句查询

##### 2.1 全量查询

```mysql
select * from student;
```

##### 2.2 查询指定的字段

```mysql
select sno,sname,class,point,email from student;
```

##### 2.3 查询计算并排序

```mysql
select clon,sno,point * 0.3 +credit * 0.7 as final 
from student 
order by clon,final desc ;

# 默认为：从小到大、desc 从大到小
```

## 3、逻辑运算符的使用

##### 3.1 like 的用法

```mysql
select name,sex,email from student where name like \'___\';
select sno,name,clno,email from student where email like \'%163%\';
```

##### 3.2 between 的用法

```mysql
# 注意对应的是 [2,5] 闭区间
select con,cname,hour from course where score between 2 and 5;
```

##### 3.3 in 的用法

```mysql
select * from student where id in(1,2,3,4,5);
```

##### 3.4 is 的用法

```mysql
select * from student where id is null;
select * from student where id is not null;
```

## 4、连接查询操作

##### 4.1 左外/右外连接

```mysql
select s.no,s.sname,s.phone 
from student s 
left join 
student cs 
on year(s.birth) = year(cs.birth) 
where s.sname = ‘耿娇’;
```

##### 4.2 内连接（全连接）

```mysql
select sname,cno,cname,term from student s,course c where sname like ‘王%’ and s.cno = c.cno; 
```

## 5、聚集函数

##### 5.1 max 的使用

```mysql
select max(point) as max from student;
```

##### 5.2 min 的使用

```mysql
select max(point) as max from student;
```

##### 5.3 avg 的使用

```mysql
select avg(score) as score from student;
```

##### 5.4 count 的使用

```mysql
select count(*) as count from student;
```

## 6、分组

##### group by 的使用

```mysql
select sex from student group by sex;
```

##### having 的使用

```mysql
select `course-class`.cno from `course-class` group by `course-class`.cno having count(*) >= 2;
```

```mysql
select sno from score where score.score >= 90 group by sno having count(*) >= 2;
```

## 7、ANY/ALL/子查询

##### 7.1 子查询

```mysql
select sno,sname,point 
from student 
where sno = (
    select score.sno from score where score = (select max(score) from score)
);
```

```mysql
 select distinct clno 
 from student 
 where point > (
     select avg(point) from student 
     where clno = (select class.clno from class where clname = \'软件工程1班\')
 );
```



##### 7.2 ANY 的用法

```mysql
# ANY：只要表达式与子查询返回的任意一个值满足比较条件，结果就为 TRUE。（相当于 “或” 的逻辑）
select student_name, score 
from scores 
where subject = \'数学\' 
and score > any (select score from scores where subject = \'语文\' and score < 80);
```

##### 7.3 ALL 用法

```mysql
# ALL：“全部满足才可以”，表达式必须和子查询结果中所有值都匹配，条件才为真；
select student_name, score 
from scores 
where subject = \'数学\' 
and score < ALL (select score from scores where subject = \'语文\' and score > 80);
```

## 8、exists 的用法

##### 用法示例

```mysql
select sno,sname 
from student 
where not exists(
    select `course-class`.clno 
    from `course-class` 
    where `course-class`.clno in (select clno from student where sname = \'张明\') 
    and `course-class`.clno = student.clno
);
```

## 9、插入更新删除数据的方法

##### 9.1 更新数据

```mysql
update student set sex=’女’ where sno = 0922221326;
```

##### 9.2 删除数据

```mysql
delete from student where sno = \'20231514102\';
```

##### 9.3 批量插入

```mysql
create table student_backup like student;
insert into student_backup select * from student where point > 70;
```

```mysql
create table student_detail as
select student.sno,sname,student.clno,cname,score,usual from student
left join `course-class` on student.clno = `course-class`.clno
left join course on `course-class`.cno = course.cno
left join score on student.sno = score.sno;
```

##### 9.4 删除

```mysql
delete s from student_detail s join class c on s.clno = c.clno where c.department = \'计算机学院\';
```

```mysql
delete sc,s from student s join score sc on s.sno = sc.sno where s.sno = 0922221326;
```

## 10、视图的创建与删除

##### 10.1 创建视图

```mysql
create view c_course(no,name,credit,hour,term) 
as
select cno,cname,credit,hour,term from course where credit > 3;
```

##### 10.2 查询视图

​		与查询正常的表一样

## 11、约束

##### 11.1 添加主键约束

```mysql
alter table student add primary key(sno);
```

##### 11.2 添加外键约束

```mysql
alter table score add foreign key(sno) references student(sno);
```

##### 11.3 添加UNIQUE约束

```mysql
alter table class add unique(clname,department);
```

##### 11.4 添加CHECK约束

```mysql
alter table student_bak add constraint stuendt_bak_chk check(point >= 200 and point <= 900);
```

##### 11.5 添加唯一索引

```mysql
alter table teacher add constraint uq_tname unique(tna);
```

##### 11.6 添加更新/删除约束

```mysql
alter table score
	# 当 score 的 cno 更新时，course 的 cno 也随之更新
    add foreign key(cno) references course 中的(cno) on update cascade,
    # 当 score 的 sno 删除时，course 的 student 也随之删除
    add foreign key(sno) references student(sno) on delete cascade;
```

## 12、存储过程

##### 12.1 存储过程的格式

```mysql
delimiter //;
create procedure query_student_grade_level(
    in s_name varchar(50),
    in c_name varchar(50),
    out result varchar(50)
)
begin
    declare student_grade int default null;
    declare c_no varchar(50);
    declare s_no varchar(50);
    select cno into c_no from course where cname = c_name;
    select sno into s_no from student where sname = s_name;
    select score into student_grade from score where sno = s_no and cno = c_no;
    set result = case
        when student_grade is null then \'没有选修\'
        when student_grade < 60 then \'不及格\'
        when student_grade <= 69 then \'及格\'
        when student_grade <= 79 then \'中等\'
        when student_grade <= 89 then \'良好\'
        when student_grade <= 100 then \'优秀\'
        else \'无效成绩\'
    end;
end;
delimiter ;
```', '2026-01-06 17:09:37', '2026-01-06 17:09:17', '本内容系统总结了MySQL数据库SQL语句的使用，涵盖表结构创建与修改、数据查询、逻辑运算、连接操作、聚集函数、分组、子查询、exists、数据增删改、视图、约束及存储过程等核心知识点，适合用于复习和考试准备。', 'http://123.57.144.143:9000/dz-blog/9f1b28194a9a3c68e5b1732f1e01f85e.png', 247, 26, 76);
