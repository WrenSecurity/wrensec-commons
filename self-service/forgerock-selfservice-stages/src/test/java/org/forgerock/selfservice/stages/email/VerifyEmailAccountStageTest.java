/*
 * The contents of this file are subject to the terms of the Common Development and
 * Distribution License (the License). You may not use this file except in compliance with the
 * License.
 *
 * You can obtain a copy of the License at legal/CDDLv1.0.txt. See the License for the
 * specific language governing permission and limitations under the License.
 *
 * When distributing Covered Software, include this CDDL Header Notice in each file and include
 * the License file at legal/CDDLv1.0.txt. If applicable, add the following below the CDDL
 * Header, with the fields enclosed by brackets [] replaced by your own identifying
 * information: "Portions copyright [year] [name of copyright owner]".
 *
 * Copyright 2015 ForgeRock AS.
 * Portions Copyright 2018-2026 Wren Security.
 */

package org.forgerock.selfservice.stages.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.forgerock.json.JsonValue.field;
import static org.forgerock.json.JsonValue.json;
import static org.forgerock.json.JsonValue.object;
import static org.forgerock.json.test.assertj.AssertJJsonValueAssert.assertThat;
import static org.forgerock.selfservice.core.ServiceUtils.INITIAL_TAG;
import static org.forgerock.selfservice.stages.CommonStateFields.ACCOUNT_NOT_FOUND_FIELD;
import static org.forgerock.selfservice.stages.CommonStateFields.EMAIL_FIELD;
import static org.forgerock.selfservice.stages.CommonStateFields.USER_FIELD;
import static org.forgerock.selfservice.stages.email.VerifyEmailAccountStage.REQUIREMENT_KEY_CODE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.assertj.core.api.Assertions;
import org.forgerock.json.JsonValue;
import org.forgerock.json.resource.ActionRequest;
import org.forgerock.json.resource.BadRequestException;
import org.forgerock.json.resource.Connection;
import org.forgerock.json.resource.ConnectionFactory;
import org.forgerock.json.resource.Request;
import org.forgerock.selfservice.core.ProcessContext;
import org.forgerock.selfservice.core.StageResponse;
import org.forgerock.selfservice.core.snapshot.SnapshotTokenCallback;
import org.forgerock.util.i18n.PreferredLocales;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Unit test for {@link VerifyEmailAccountStage}.
 *
 * @since 0.2.0
 */
public final class VerifyEmailAccountStageTest {

    private static final String TEST_EMAIL_ID = "test@forgerock.com";
    private static final  String INFO_MAIL_ID = "info@admin.org";

    private VerifyEmailAccountStage verifyEmailStage;
    @Mock
    private ProcessContext context;
    @Mock
    private ConnectionFactory factory;
    @Mock
    private Connection connection;

    private VerifyEmailAccountConfig config;

    @BeforeMethod
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);

        config = newVerifyEmailAccountConfig();
        verifyEmailStage = new VerifyEmailAccountStage(factory);
    }

    @Test(expectedExceptions = BadRequestException.class)
    public void testGatherInitialRequirementsNoEmailInContext() throws Exception {
        // When
        verifyEmailStage.gatherInitialRequirements(context, config);
    }

    @Test
    public void testGatherInitialRequirementsWithEmailInContext() throws Exception {
        // Given
        given(context.containsState(EMAIL_FIELD)).willReturn(true);
        given(context.getState(EMAIL_FIELD)).willReturn(newJsonValueWithEmail());

        // When
        JsonValue jsonValue = verifyEmailStage.gatherInitialRequirements(context, config);

        // Then
        assertThat(jsonValue).isEmpty();
    }

    @Test (expectedExceptions = BadRequestException.class,
            expectedExceptionsMessageRegExp = "Unable to verify email")
    public void testGatherInitialRequirementsAccountNotFound() throws Exception {
        // Given
        given(context.containsState(ACCOUNT_NOT_FOUND_FIELD)).willReturn(true);
        given(context.getState(ACCOUNT_NOT_FOUND_FIELD)).willReturn(json(true));

        // When
        verifyEmailStage.gatherInitialRequirements(context, config);
    }

    @Test
    public void testGatherInitialRequirementsAccountNotFoundAndIgnoreEmptyResultFlagEnabled() throws Exception {
        // Given
        config.setIgnoreEmptyResult(true);
        given(context.containsState(ACCOUNT_NOT_FOUND_FIELD)).willReturn(true);
        given(context.getState(ACCOUNT_NOT_FOUND_FIELD)).willReturn(json(true));

        // When
        JsonValue jsonValue = verifyEmailStage.gatherInitialRequirements(context, config);

        // Then
        assertThat(jsonValue).isEmpty();
    }

    @Test (expectedExceptions = BadRequestException.class,
            expectedExceptionsMessageRegExp = "Unable to verify email")
    public void testGatherInitialRequirementsWithNullEmailAndIgnoreEmptyResultFlagEnabled() throws Exception {
        // Given
        config.setIgnoreEmptyResult(true);
        given(context.containsState(EMAIL_FIELD)).willReturn(true);
        given(context.getState(EMAIL_FIELD)).willReturn(newJsonValueWithEmptyEmail());

        // When
        verifyEmailStage.gatherInitialRequirements(context, config);
    }

    @Test (expectedExceptions = BadRequestException.class,
            expectedExceptionsMessageRegExp = "Unable to verify email")
    public void testGatherInitialRequirementsNoEmailInContextAndIgnoreEmptyResultFlagEnabled() throws Exception {
        // Given
        config.setIgnoreEmptyResult(true);

        // When
        verifyEmailStage.gatherInitialRequirements(context, config);
    }

    @Test (expectedExceptions = BadRequestException.class,
            expectedExceptionsMessageRegExp = "Unable to verify email")
    public void testAdvanceInitialStageAccountNotFound() throws Exception {
        // Given
        given(context.containsState(ACCOUNT_NOT_FOUND_FIELD)).willReturn(true);
        given(context.getState(ACCOUNT_NOT_FOUND_FIELD)).willReturn(json(true));
        given(context.getStageTag()).willReturn(INITIAL_TAG);

        // When
        verifyEmailStage.advance(context, config);
    }

    @Test
    public void testAdvanceInitialStageAccountNotFoundAndIgnoreEmptyResultFlagEnabled() throws Exception {
        // Given
        given(context.containsState(ACCOUNT_NOT_FOUND_FIELD)).willReturn(true);
        given(context.getState(ACCOUNT_NOT_FOUND_FIELD)).willReturn(json(true));
        given(context.getStageTag()).willReturn(INITIAL_TAG);
        config.setIgnoreEmptyResult(true);

        // When
        StageResponse stageResponse = verifyEmailStage.advance(context, config);

        // Then
        Assertions.assertThat(stageResponse.getStageTag()).isSameAs("validateCode");
        assertThat(stageResponse.getRequirements()).stringAt("/description").isEqualTo("Verify emailed code");
        assertThat(stageResponse.getRequirements()).stringAt("properties/code/description")
                .isEqualTo("Enter code emailed");
        Assertions.assertThat(stageResponse.getCallback()).isNull();
        verify(context).putState(eq("code"), any(String.class));
    }

    @Test
    public void testAdvanceInitialStageWithRealEmailAndIgnoreEmptyResultFlagEnabled() throws Exception {
        // Given
        given(context.containsState(EMAIL_FIELD)).willReturn(true);
        given(context.getState(EMAIL_FIELD)).willReturn(newJsonValueWithEmail());
        given(context.getStageTag()).willReturn(INITIAL_TAG);
        config.setIgnoreEmptyResult(true);

        // When
        StageResponse stageResponse = verifyEmailStage.advance(context, config);

        // Then
        Assertions.assertThat(stageResponse.getStageTag()).isSameAs("validateCode");
        assertThat(stageResponse.getRequirements()).stringAt("/description").isEqualTo("Verify emailed code");
        assertThat(stageResponse.getRequirements()).stringAt("properties/code/description")
                .isEqualTo("Enter code emailed");
        Assertions.assertThat(stageResponse.getCallback()).isNotNull().isInstanceOf(SnapshotTokenCallback.class);
    }

    @Test (expectedExceptions = BadRequestException.class,
            expectedExceptionsMessageRegExp = "Unable to verify email")
    public void testAdvanceInitialStageWithoutEmailAddress() throws Exception {
        // Given
        given(context.getInput()).willReturn(newEmptyJsonValue());
        given(context.getStageTag()).willReturn(INITIAL_TAG);

        // When
        verifyEmailStage.advance(context, config);
    }

    @Test
    public void testAdvanceInitialStage() throws Exception {
        // Given
        given(context.containsState(EMAIL_FIELD)).willReturn(true);
        given(context.getState(EMAIL_FIELD)).willReturn(newJsonValueWithEmail());

        given(context.getStageTag()).willReturn(INITIAL_TAG);

        // When
        StageResponse stageResponse = verifyEmailStage.advance(context, config);

        // Then
        Assertions.assertThat(stageResponse.getStageTag()).isSameAs("validateCode");
        assertThat(stageResponse.getRequirements()).stringAt("/description").isEqualTo("Verify emailed code");
        assertThat(stageResponse.getRequirements()).stringAt("properties/code/description")
                .isEqualTo("Enter code emailed");
        Assertions.assertThat(stageResponse.getCallback()).isNotNull().isInstanceOf(SnapshotTokenCallback.class);
    }

    @Test
    public void testAdvanceEmailProcessing() throws Exception {
        // Given
        given(context.containsState(EMAIL_FIELD)).willReturn(true);
        given(context.getState(EMAIL_FIELD)).willReturn(json(TEST_EMAIL_ID));
        given(context.getInput()).willReturn(newEmptyJsonValue());

        given(context.containsState(USER_FIELD)).willReturn(true);
        JsonValue user = newJsonValueUser();
        given(context.getState(USER_FIELD)).willReturn(user);

        given(context.getStageTag()).willReturn(INITIAL_TAG);

        // When
        verifyEmailStage.advance(context, config);

        // Then
        ArgumentCaptor<String> putStateArgumentCaptor = ArgumentCaptor.forClass(String.class);
        verify(context).putState(eq(REQUIREMENT_KEY_CODE), putStateArgumentCaptor.capture());
    }


    @Test
    public void testAdvanceCallbackSendMail() throws Exception {
        // Given
        given(context.getStageTag()).willReturn(INITIAL_TAG);

        List<Locale> locales = new ArrayList<>();
        locales.add(Locale.ENGLISH);
        PreferredLocales preferredLocales = new PreferredLocales(locales);

        Request request = mock(Request.class);
        given(request.getPreferredLocales()).willReturn(preferredLocales);
        given(context.getRequest()).willReturn(request);

        given(context.containsState(EMAIL_FIELD)).willReturn(true);
        given(context.getState(EMAIL_FIELD)).willReturn(newJsonValueWithEmail());

        given(factory.getConnection()).willReturn(connection);

        // When
        StageResponse stageResponse = verifyEmailStage.advance(context, config);
        SnapshotTokenCallback callback = stageResponse.getCallback();
        callback.snapshotTokenPreview(context, "token1");

        // Then
        ArgumentCaptor<ActionRequest> actionRequestArgumentCaptor =  ArgumentCaptor.forClass(ActionRequest.class);
        verify(connection).action(any(), actionRequestArgumentCaptor.capture());
        ActionRequest actionRequest = actionRequestArgumentCaptor.getValue();

        assertThat(actionRequest.getAction()).isSameAs("send");
        assertThat(actionRequest.getAdditionalParameter("someflag")).isEqualTo("true");
        assertThat(actionRequest.getContent()).stringAt("/to").isEqualTo(TEST_EMAIL_ID);
        assertThat(actionRequest.getContent()).stringAt("/from").isEqualTo(INFO_MAIL_ID);
        assertThat(actionRequest.getContent()).stringAt("/subject")
                .isEqualTo(config.getSubjectTranslations().get(Locale.ENGLISH));
        assertThat(actionRequest.getContent()).stringAt("/body").matches(
                "<h3>This is your reset email\\.</h3><h4>"
                + "<a href=\"http://localhost:9999/example/#passwordReset/&token=token1&code="
                + "[\\w\\d]{8}-[\\w\\d]{4}-[\\w\\d]{4}-[\\w\\d]{4}-[\\w\\d]{12}\">Email verification link</a></h4>"
        );
    }

    @Test (expectedExceptions = BadRequestException.class, expectedExceptionsMessageRegExp = "Input code is missing")
    public void testAdvanceValidateCodeStageWhenInputCodeIsMissing() throws Exception {
        // Given
        given(context.getStageTag()).willReturn("validateCode");
        given(context.getState("code")).willReturn(json("code1"));
        given(context.getInput()).willReturn(json(object(field("code", null))));

        // When
        verifyEmailStage.advance(context, config);
    }

    @Test (expectedExceptions = BadRequestException.class, expectedExceptionsMessageRegExp = "Invalid code")
    public void testAdvanceValidateCodeStageWhenCodeIsInvalid() throws Exception {
        // Given
        given(context.getStageTag()).willReturn("validateCode");
        given(context.getState("code")).willReturn(json("code1"));
        given(context.getInput()).willReturn(json(object(field("code", "code2"))));

        // When
        verifyEmailStage.advance(context, config);
    }

    @Test
    public void testAdvanceValidateCodeStage() throws Exception {
        // Given
        given(context.getStageTag()).willReturn("validateCode");
        given(context.getState("code")).willReturn(json("code1"));
        given(context.getInput()).willReturn(json(object(field("code", "code1"))));

        // When
        StageResponse stageResponse = verifyEmailStage.advance(context, config);

        // Then
        assertThat(stageResponse.getStageTag()).isSameAs(INITIAL_TAG);
        assertThat(stageResponse.getRequirements()).isEmpty();
        assertThat(stageResponse.getCallback()).isNull();
    }

    @Test
    public void testAdvanceSkipEmailValidateStage() throws Exception {
        // Given
        given(context.getState("skipValidation")).willReturn(json(true));

        // When
        StageResponse stageResponse = verifyEmailStage.advance(context, config);

        // Then
        assertThat(stageResponse.getStageTag()).isSameAs(INITIAL_TAG);
        assertThat(stageResponse.getRequirements()).isEmpty();
        assertThat(stageResponse.getCallback()).isNull();
    }

    private JsonValue newEmptyJsonValue() {
        return json(object());
    }

    private JsonValue newJsonValueWithEmail() {
        return json(TEST_EMAIL_ID);
    }

    private JsonValue newJsonValueWithEmptyEmail() {
        return json(null);
    }

    private JsonValue newJsonValueUser() {
        return json(object(
                field("firstName", "first name"),
                field("_Id", "user1")));
    }

    private VerifyEmailAccountConfig newVerifyEmailAccountConfig() {
        return new VerifyEmailAccountConfig()
                .setIdentityEmailField("mail")
                .setEmailServiceParameters(newParameterMap())
                .setMessageTranslations(newMessageMap())
                .setVerificationLinkToken("%link%")
                .setVerificationLink("http://localhost:9999/example/#passwordReset/")
                .setEmailServiceUrl("/email")
                .setFrom(INFO_MAIL_ID)
                .setSubjectTranslations(newSubjectMap())
                .setMimeType("html");
    }

    private Map<String, String> newParameterMap() {
        Map<String, String> parameterMap = new HashMap<>();
        parameterMap.put("someflag", "true");
        return parameterMap;
    }

    private Map<Locale, String> newMessageMap() {
        Map<Locale, String> messageMap = new HashMap<>();
        messageMap.put(Locale.ENGLISH, "<h3>This is your reset email.</h3>"
                + "<h4><a href=\"%link%\">Email verification link</a></h4>");
        return messageMap;
    }

    private Map<Locale, String> newSubjectMap() {
        Map<Locale, String> subjectMap = new HashMap<>();
        subjectMap.put(Locale.ENGLISH, "Reset password email");
        subjectMap.put(Locale.GERMAN, "Deutsch Thema");
        return subjectMap;
    }

}
