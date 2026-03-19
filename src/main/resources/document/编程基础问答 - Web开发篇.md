# 编程基础知识问答 - Web开发篇

#### HTTP请求方法GET和POST有什么区别？
GET和POST是HTTP协议中最常用的两种请求方法。GET请求将参数附加在URL之后，以?分隔，长度受URL长度限制（通常不超过2KB），参数在浏览器地址栏可见，不适合传输敏感数据，浏览器会缓存GET请求。POST请求将参数放在请求体中，没有大小限制，参数不可见，安全性更高，浏览器不会缓存POST请求。GET用于获取资源，幂等且安全；POST用于提交数据，非幂等且不安全。在实际开发中，查询数据用GET，提交表单或敏感数据用POST。

#### RESTful API设计规范是什么？
RESTful是一种软件架构风格，设计原则包括：1）使用HTTP动词表示操作：GET查询、POST创建、PUT更新、DELETE删除；2）使用名词表示资源：如/users表示用户资源；3）使用HTTP状态码表示结果：200成功、201创建、404未找到、500服务器错误；4）无状态：每个请求包含所有必要信息；5）返回JSON或XML格式数据。示例：GET /users获取用户列表、POST /users创建用户、GET /users/1获取ID为1的用户、PUT /users/1更新用户、DELETE /users/1删除用户。

#### 什么是跨域请求？如何解决跨域问题？
跨域是指浏览器出于安全考虑，阻止不同源（协议、域名、端口任一不同）的资源请求。解决跨域的常用方案：1）CORS（跨域资源共享）：在服务器端设置响应头Access-Control-Allow-Origin；2）JSONP：利用script标签不受同源策略限制，只能用于GET请求；3）代理服务器：通过Nginx或后端服务转发请求；4）WebSocket：双向通信协议不受同源限制；5）postMessage：用于iframe间通信。生产环境推荐使用CORS或后端代理方案。

#### session和cookie有什么区别？
cookie是存储在客户端浏览器的小型文本文件，大小限制约4KB，可设置过期时间，会随每次请求发送到服务器。session是存储在服务器端的对象，大小无限制，通过sessionId识别用户，sessionId通常存储在cookie中。cookie适合存储少量不敏感数据如用户偏好设置；session适合存储敏感数据如登录状态。cookie可被用户禁用或删除，session数据保存在服务器更安全但会增加服务器内存压力。使用session时需注意session过期时间和分布式环境下的session共享问题。

#### 前端如何防止XSS攻击？
XSS（跨站脚本攻击）指攻击者在网页中注入恶意脚本代码。防护措施：1）输入过滤：对用户输入进行验证和过滤，移除或编码危险字符；2）输出编码：在将数据输出到HTML时进行HTML实体编码，如将<转义为&lt；3）使用HttpOnly属性：标记cookie不能被JavaScript访问；4）使用Content Security Policy（CSP）：限制页面可执行的脚本来源；5）使用React、Vue等框架的自动转义功能。开发时应遵循"输入过滤、输出编码"原则，对任何用户输入都应视为不可信。
