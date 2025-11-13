document.addEventListener('DOMContentLoaded', function() {
    const chatForm = document.getElementById('chatForm');
    const questionInput = document.getElementById('questionInput');
    const chatMessages = document.getElementById('chatMessages');

    chatForm.addEventListener('submit', async function(e) {
        e.preventDefault();

        const question = questionInput.value.trim();
        if (!question) return;

        // 사용자 메시지 추가
        addMessage(question, 'user');

        // 입력창 초기화 및 비활성화
        questionInput.value = '';
        questionInput.disabled = true;

        // 로딩 메시지 추가
        const loadingMessageId = addLoadingMessage();

        try {
            // API 호출
            const response = await fetch('/chatbot/qna/v1', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify({ question: question })
            });

            if (!response.ok) {
                throw new Error('API 요청 실패');
            }

            const data = await response.json();

            // 로딩 메시지 제거
            removeLoadingMessage(loadingMessageId);

            // 봇 응답 추가
            if (data.result === 'SUCCESS' && data.data && data.data.answer) {
                addMessage(data.data.answer, 'bot');
            } else {
                addMessage('죄송합니다. 답변을 찾을 수 없습니다.', 'bot');
            }

        } catch (error) {
            console.error('Error:', error);

            // 로딩 메시지 제거
            removeLoadingMessage(loadingMessageId);

            // 에러 메시지 표시
            addMessage('죄송합니다. 오류가 발생했습니다. 잠시 후 다시 시도해주세요.', 'bot');

        } finally {
            // 입력창 활성화 및 포커스
            questionInput.disabled = false;
            questionInput.focus();
        }
    });

    function addMessage(text, type) {
        const messageDiv = document.createElement('div');
        messageDiv.className = `message ${type}-message`;

        const contentDiv = document.createElement('div');
        contentDiv.className = 'message-content';

        const p = document.createElement('p');
        p.textContent = text;

        contentDiv.appendChild(p);
        messageDiv.appendChild(contentDiv);
        chatMessages.appendChild(messageDiv);

        // 스크롤을 최하단으로
        chatMessages.scrollTop = chatMessages.scrollHeight;
    }

    function addLoadingMessage() {
        const messageDiv = document.createElement('div');
        messageDiv.className = 'message bot-message';
        messageDiv.id = 'loading-message';

        const contentDiv = document.createElement('div');
        contentDiv.className = 'message-content';

        const loadingDiv = document.createElement('div');
        loadingDiv.className = 'loading-dots';
        loadingDiv.innerHTML = '<span></span><span></span><span></span>';

        contentDiv.appendChild(loadingDiv);
        messageDiv.appendChild(contentDiv);
        chatMessages.appendChild(messageDiv);

        // 스크롤을 최하단으로
        chatMessages.scrollTop = chatMessages.scrollHeight;

        return 'loading-message';
    }

    function removeLoadingMessage(messageId) {
        const loadingMessage = document.getElementById(messageId);
        if (loadingMessage) {
            loadingMessage.remove();
        }
    }
});
