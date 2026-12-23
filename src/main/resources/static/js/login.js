// 等待DOM加载完成
document.addEventListener('DOMContentLoaded', function() {
    console.log('JagentFlow 登录页面已加载');

    // 初始化Vue应用
    new Vue({
        el: '#app',
        data: {
            loginForm: {
                username: '',
                password: '',
                remember: false
            },
            focusedField: null,
            showPassword: false,
            loading: false,
            errorMessage: '',
            successMessage: ''
        },

        created() {
            // 检查是否有保存的登录信息
            const savedUsername = localStorage.getItem('jagentflow_username');
            if (savedUsername) {
                this.loginForm.username = savedUsername;
                this.loginForm.remember = true;
            }
        },

        methods: {
            togglePassword() {
                this.showPassword = !this.showPassword;
            },

            async handleLogin() {
                if (!this.validateForm()) return;

                this.loading = true;
                this.errorMessage = '';

                try {
                    const result = await this.callLoginApi();

                    if (result.code === 200) {
                        this.handleLoginSuccess(result);
                    } else {
                        this.handleLoginError(result.message);
                    }
                } catch (error) {
                    this.handleLoginError('网络错误，请稍后重试');
                    console.error('登录错误:', error);
                } finally {
                    this.loading = false;
                }
            },

            validateForm() {
                if (!this.loginForm.username.trim()) {
                    this.showNotification('请输入用户名', 'error');
                    return false;
                }
                if (!this.loginForm.password) {
                    this.showNotification('请输入密码', 'error');
                    return false;
                }
                if (this.loginForm.password.length < 6) {
                    this.showNotification('密码长度不能少于6位', 'error');
                    return false;
                }
                return true;
            },

            async callLoginApi() {
                const apiUrl = '/auth/login';

                const response = await fetch(apiUrl, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                        'Accept': 'application/json'
                    },
                    body: JSON.stringify({
                        username: this.loginForm.username,
                        password: this.loginForm.password
                    })
                });

                const result = await response.json();
                // ⭐ 保持原版结构，只适配Result格式
                return result;
            },

            handleLoginSuccess(result) {
                const { token, username, role } = result.data;

                localStorage.setItem('jagentflow_token', token);

                if (this.loginForm.remember) {
                    localStorage.setItem('jagentflow_username', username);
                } else {
                    localStorage.removeItem('jagentflow_username');
                }

                this.showNotification('登录成功，正在跳转...', 'success');

                setTimeout(() => {
                    window.location.href = '/index.html';
                }, 1500);
            },

            handleLoginError(message) {
                this.errorMessage = message || '登录失败，请检查用户名和密码';
                this.showNotification(this.errorMessage, 'error');
            },

            showNotification(message, type = 'info') {
                let container = document.querySelector('.notification-container');
                if (!container) {
                    container = document.createElement('div');
                    container.className = 'notification-container';
                    document.body.appendChild(container);

                    const style = document.createElement('style');
                    style.textContent = `
                        .notification-container {
                            position: fixed;
                            top: 20px;
                            right: 20px;
                            z-index: 9999;
                        }
                        .notification {
                            background: rgba(20, 25, 35, 0.95);
                            backdrop-filter: blur(10px);
                            border: 1px solid var(--border-color);
                            border-radius: 12px;
                            padding: 1rem 1.5rem;
                            margin-bottom: 10px;
                            color: var(--text-primary);
                            font-size: 0.9rem;
                            transform: translateX(100%);
                            animation: slideIn 0.3s ease forwards;
                            box-shadow: var(--card-shadow);
                        }
                        .notification.success { border-left: 4px solid #10b981; }
                        .notification.error { border-left: 4px solid #ef4444; }
                        .notification.info { border-left: 4px solid #3b82f6; }
                        @keyframes slideIn { to { transform: translateX(0); } }
                        @keyframes slideOut { to { transform: translateX(100%); opacity:0; } }
                    `;
                    document.head.appendChild(style);
                }

                const notification = document.createElement('div');
                notification.className = `notification ${type}`;
                notification.textContent = message;
                container.appendChild(notification);

                setTimeout(() => {
                    notification.style.animation = 'slideOut 0.3s ease forwards';
                    setTimeout(() => {
                        notification.remove();
                        if (container.children.length === 0) container.remove();
                    }, 300);
                }, 3000);
            },

            clearForm() {
                this.loginForm.username = '';
                this.loginForm.password = '';
                this.loginForm.remember = false;
                this.focusedField = null;
                this.showPassword = false;
                this.errorMessage = '';
            },

            isLoggedIn() {
                return !!localStorage.getItem('jagentflow_token');
            }
        },

        watch: {
            'loginForm.username': function() { this.errorMessage = ''; },
            'loginForm.password': function() { this.errorMessage = ''; }
        }
    });
});